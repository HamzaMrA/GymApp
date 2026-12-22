package com.hamza.gymapp.logic.score;

import com.hamza.gymapp.logic.program.StartWeightCalculator;
import com.hamza.gymapp.logic.workout.SessionRecord;
import com.hamza.gymapp.logic.workout.SetRecord;

import java.util.List;

/**
 * Seans puanı (0–100): 0,4 × Tamamlama + 0,4 × Hedef + 0,2 × İlerleme. Ağırlıklar tasarım
 * tercihidir (bilimsel değil). Saklanmaz; kayıtlardan hesaplanır.
 *
 * - Tamamlama (sadece planlı hareketler): yapılan set / planlanan set; fazla set eksik seti kapatmaz.
 * - Hedef (sadece planlı hareketler): her sette tekrar ≥ alt sınır ve ağırlık ≥ hedef → 1;
 *   değilse (tekrar × ağırlık) / (alt sınır × hedef), en fazla 1. Vücut ağırlığı hareketinde ve hedef
 *   ağırlığı olmayan (ilk kayıt) sette sadece tekrar / alt sınır.
 * - İlerleme (tüm hareketler): her set geçen seansın aynı sıradaki setiyle kıyaslanır. Daha ağır
 *   (alt sınır tutturuldu) veya aynı ağırlıkta daha çok tekrar → 100; aynı → 70; aynı ağırlıkta daha
 *   az tekrar → 40; kurala uymayan ağırlık değişiminde tahmini 1RM kıyası (±%2,5 içi 70, üstü 100,
 *   −%2,5 ile −%5 arası 40, daha fazla düşüş 0). İlk kayıt ve kuralın düşürdüğü ağırlık hesaplanmaz.
 * - Hareket puanı set puanlarının, bileşen puanı hareket puanlarının ortalamasıdır. Hesaplanamayan
 *   bileşen (ör. ilk antrenmanda İlerleme, serbest antrenmanda Tamamlama ve Hedef) dışarıda kalır,
 *   kalanların ağırlıkları oranlanır.
 */
public final class SessionScore {

    public static final double WEIGHT_COMPLETION = 0.4;
    public static final double WEIGHT_TARGET = 0.4;
    public static final double WEIGHT_PROGRESS = 0.2;

    /** İlerleme puanları */
    static final int PROGRESS_BETTER = 100;
    static final int PROGRESS_SAME = 70;
    static final int PROGRESS_WORSE = 40;
    static final int PROGRESS_MUCH_WORSE = 0;
    /** Tahmini 1RM kıyasında "aynı" sayılan fark ve "çok düşüş" sınırı */
    static final double ONE_REP_MAX_TOLERANCE = 0.025;
    static final double ONE_REP_MAX_DROP = 0.05;
    private static final double EPSILON = 1e-9;

    private SessionScore() {
    }

    /** Antrenmandaki bir hareket */
    public static final class ExerciseInput {
        /** Planlanan set sayısı; plan dışı harekette null */
        public final Integer plannedSets;
        /** Plandaki hedef ağırlık; ilk kayıtta (kalibrasyon) null */
        public final Double targetWeightKg;
        public final int lowerBound;
        public final boolean bodyweight;
        /** Yapılan (onaylı) setler, sırasıyla */
        public final List<SetRecord> sets;
        /** Aynı hareketin geçen seansı; ilk kayıtta null */
        public final SessionRecord previous;
        /** Ağırlık bu seansta ilerleme kuralı gereği düşürülmüştü (İlerleme hesaplanmaz) */
        public final boolean plannedDecrease;

        public ExerciseInput(Integer plannedSets, Double targetWeightKg, int lowerBound, boolean bodyweight,
                             List<SetRecord> sets, SessionRecord previous, boolean plannedDecrease) {
            this.plannedSets = plannedSets;
            this.targetWeightKg = targetWeightKg;
            this.lowerBound = lowerBound;
            this.bodyweight = bodyweight;
            this.sets = sets;
            this.previous = previous;
            this.plannedDecrease = plannedDecrease;
        }
    }

    /** Puan ve kırılımı (0–100, yuvarlanmış); hesaplanamayan değer null */
    public static final class Result {
        public final Integer completion;
        public final Integer target;
        public final Integer progress;
        public final Integer total;

        Result(Integer completion, Integer target, Integer progress, Integer total) {
            this.completion = completion;
            this.target = target;
            this.progress = progress;
            this.total = total;
        }
    }

    public static Result compute(List<ExerciseInput> exercises) {
        Double completion = completion(exercises);
        Double target = target(exercises);
        Double progress = progress(exercises);

        double sum = 0;
        double weights = 0;
        if (completion != null) {
            sum += WEIGHT_COMPLETION * completion;
            weights += WEIGHT_COMPLETION;
        }
        if (target != null) {
            sum += WEIGHT_TARGET * target;
            weights += WEIGHT_TARGET;
        }
        if (progress != null) {
            sum += WEIGHT_PROGRESS * progress;
            weights += WEIGHT_PROGRESS;
        }
        Integer total = weights > 0 ? (int) Math.round(sum / weights) : null;
        return new Result(round(completion), round(target), round(progress), total);
    }

    /** Yapılan set / planlanan set (hareket başına planlananı aşan set sayılmaz) */
    static Double completion(List<ExerciseInput> exercises) {
        int planned = 0;
        int done = 0;
        for (ExerciseInput e : exercises) {
            if (e.plannedSets == null || e.plannedSets <= 0) continue;
            planned += e.plannedSets;
            done += Math.min(e.sets.size(), e.plannedSets);
        }
        return planned > 0 ? 100.0 * done / planned : null;
    }

    /** Planlı hareketlerde setlerin hedefe uzaklığı (hareket ortalamalarının ortalaması) */
    static Double target(List<ExerciseInput> exercises) {
        double sum = 0;
        int count = 0;
        for (ExerciseInput e : exercises) {
            if (e.plannedSets == null || e.sets.isEmpty() || e.lowerBound <= 0) continue;
            double setSum = 0;
            for (SetRecord set : e.sets) setSum += targetOfSet(set, e);
            sum += 100.0 * setSum / e.sets.size();
            count++;
        }
        return count > 0 ? sum / count : null;
    }

    static double targetOfSet(SetRecord set, ExerciseInput e) {
        if (e.bodyweight || e.targetWeightKg == null || e.targetWeightKg <= 0) {
            return Math.min(1, (double) set.reps / e.lowerBound);
        }
        if (set.reps >= e.lowerBound && set.weightKg >= e.targetWeightKg - EPSILON) return 1;
        return Math.min(1, (set.reps * set.weightKg) / (e.lowerBound * e.targetWeightKg));
    }

    /** Geçen seansla set set kıyas (hareket ortalamalarının ortalaması) */
    static Double progress(List<ExerciseInput> exercises) {
        double sum = 0;
        int count = 0;
        for (ExerciseInput e : exercises) {
            if (e.previous == null || e.plannedDecrease) continue;
            double setSum = 0;
            int sets = 0;
            for (int i = 0; i < e.sets.size() && i < e.previous.sets.size(); i++) {
                setSum += progressOfSet(e.sets.get(i), e.previous.sets.get(i), e.lowerBound, e.bodyweight);
                sets++;
            }
            if (sets == 0) continue;
            sum += setSum / sets;
            count++;
        }
        return count > 0 ? sum / count : null;
    }

    static int progressOfSet(SetRecord current, SetRecord previous, int lowerBound, boolean bodyweight) {
        boolean sameWeight = Math.abs(current.weightKg - previous.weightKg) < EPSILON;
        if (sameWeight) return compareReps(current.reps, previous.reps);
        boolean heavier = current.weightKg > previous.weightKg;
        if (heavier && current.reps >= lowerBound) return PROGRESS_BETTER;
        if (bodyweight) {
            // Ek ağırlık değiştiyse tahmini 1RM hesaplanamaz (vücut ağırlığı bilinmiyor): tekrara bakılır
            return current.reps > previous.reps ? PROGRESS_SAME : PROGRESS_WORSE;
        }
        double change = StartWeightCalculator.epleyOneRepMax(current.weightKg, current.reps)
                / StartWeightCalculator.epleyOneRepMax(previous.weightKg, previous.reps) - 1;
        if (change > ONE_REP_MAX_TOLERANCE) return PROGRESS_BETTER;
        if (change >= -ONE_REP_MAX_TOLERANCE) return PROGRESS_SAME;
        if (change >= -ONE_REP_MAX_DROP) return PROGRESS_WORSE;
        return PROGRESS_MUCH_WORSE;
    }

    private static int compareReps(int current, int previous) {
        if (current > previous) return PROGRESS_BETTER;
        if (current == previous) return PROGRESS_SAME;
        return PROGRESS_WORSE;
    }

    private static Integer round(Double value) {
        return value == null ? null : (int) Math.round(value);
    }
}
