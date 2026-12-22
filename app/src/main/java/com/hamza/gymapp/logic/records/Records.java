package com.hamza.gymapp.logic.records;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.logic.program.StartWeightCalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * Kişisel rekorlar. Ağırlıklı harekette: tahmini 1RM rekoru (Epley; çok yüksek tekrarda formül
 * şiştiği için sadece RECORD_MAX_REPS'e kadar olan setler) ve ağırlık rekoru (en ağır set; eşitse
 * daha çok tekrarlı). Vücut ağırlığı hareketinde: tekrar rekoru. Bir hareketin ilk kaydı "yeni
 * rekor" sayılmaz (kıyaslanacak geçmiş yok).
 */
public final class Records {

    private static final double EPSILON = 1e-6;

    private Records() {
    }

    /** Tamamlanmış bir set ve yapıldığı antrenman */
    public static final class Entry {
        public final double weightKg;
        public final int reps;
        /** Antrenman tarihi (gün numarası) */
        public final long epochDay;
        public final long workoutId;

        public Entry(double weightKg, int reps, long epochDay, long workoutId) {
            this.weightKg = weightKg;
            this.reps = reps;
            this.epochDay = epochDay;
            this.workoutId = workoutId;
        }

        public double oneRepMax() {
            return StartWeightCalculator.epleyOneRepMax(weightKg, reps);
        }
    }

    /** Bir hareketin en iyileri; ilgili rekor yoksa alan null */
    public static final class Best {
        /** En yüksek tahmini 1RM'i veren set (vücut ağırlığında null) */
        public final Entry oneRepMax;
        /** En ağır set (vücut ağırlığında null) */
        public final Entry heaviest;
        /** En çok tekrarlı set (vücut ağırlığı hareketinde) */
        public final Entry mostReps;

        Best(Entry oneRepMax, Entry heaviest, Entry mostReps) {
            this.oneRepMax = oneRepMax;
            this.heaviest = heaviest;
            this.mostReps = mostReps;
        }

        public boolean isEmpty() {
            return oneRepMax == null && heaviest == null && mostReps == null;
        }
    }

    public enum Type {
        ONE_REP_MAX,
        WEIGHT,
        REPS
    }

    /** Yeni rekor: değer ve önceki rekor */
    public static final class NewRecord {
        public final Type type;
        public final double value;
        public final double previous;

        NewRecord(Type type, double value, double previous) {
            this.type = type;
            this.value = value;
            this.previous = previous;
        }
    }

    public static Best best(List<Entry> entries, boolean bodyweight) {
        Entry oneRepMax = null;
        Entry heaviest = null;
        Entry mostReps = null;
        for (Entry e : entries) {
            if (bodyweight) {
                if (mostReps == null || e.reps > mostReps.reps) mostReps = e;
                continue;
            }
            if (e.weightKg <= 0) continue;
            if (e.reps <= Constants.RECORD_MAX_REPS
                    && (oneRepMax == null || e.oneRepMax() > oneRepMax.oneRepMax() + EPSILON)) {
                oneRepMax = e;
            }
            if (heaviest == null || e.weightKg > heaviest.weightKg + EPSILON
                    || (Math.abs(e.weightKg - heaviest.weightKg) < EPSILON && e.reps > heaviest.reps)) {
                heaviest = e;
            }
        }
        return new Best(oneRepMax, heaviest, mostReps);
    }

    /**
     * Bu antrenmanın setleri öncekileri geçiyor mu? Önceki kayıt yoksa (ilk kayıt) boş liste.
     *
     * @param before  aynı hareketin bu antrenmandan önceki setleri
     * @param current bu antrenmandaki setler
     */
    public static List<NewRecord> newRecords(List<Entry> before, List<Entry> current, boolean bodyweight) {
        List<NewRecord> records = new ArrayList<>();
        if (before.isEmpty() || current.isEmpty()) return records;
        Best old = best(before, bodyweight);
        Best now = best(current, bodyweight);
        if (bodyweight) {
            if (old.mostReps != null && now.mostReps != null && now.mostReps.reps > old.mostReps.reps) {
                records.add(new NewRecord(Type.REPS, now.mostReps.reps, old.mostReps.reps));
            }
            return records;
        }
        if (old.oneRepMax != null && now.oneRepMax != null
                && now.oneRepMax.oneRepMax() > old.oneRepMax.oneRepMax() + EPSILON) {
            records.add(new NewRecord(Type.ONE_REP_MAX, now.oneRepMax.oneRepMax(), old.oneRepMax.oneRepMax()));
        }
        if (old.heaviest != null && now.heaviest != null
                && now.heaviest.weightKg > old.heaviest.weightKg + EPSILON) {
            records.add(new NewRecord(Type.WEIGHT, now.heaviest.weightKg, old.heaviest.weightKg));
        }
        return records;
    }
}
