package com.hamza.gymapp.logic.report;

import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.records.WeeklyProgress;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Haftalık rapor hesapları. Hafta Pazartesi başlar. Sadece tamamlanmış antrenmanların onaylı
 * setleri sayılır. Hesaplanan değerler saklanmaz, her açılışta kayıtlardan üretilir.
 */
public final class WeeklyReport {

    private WeeklyReport() {
    }

    /** Onaylı bir set ve ait olduğu antrenman/hareket */
    public static final class SetRow {
        public final long workoutId;
        public final long epochDay;
        public final long exerciseId;
        public final String exerciseName;
        public final boolean bodyweight;
        public final double weightKg;
        public final int reps;

        public SetRow(long workoutId, long epochDay, long exerciseId, String exerciseName, boolean bodyweight,
                      double weightKg, int reps) {
            this.workoutId = workoutId;
            this.epochDay = epochDay;
            this.exerciseId = exerciseId;
            this.exerciseName = exerciseName;
            this.bodyweight = bodyweight;
            this.weightKg = weightKg;
            this.reps = reps;
        }
    }

    /** Raporun girdisi: kullanıcının tüm onaylı setleri, hareketlerin kasları, haftalık gün hedefi */
    public static final class Data {
        /** Tarih sırasında */
        public final List<SetRow> rows;
        public final Map<Long, List<MuscleGroup.Link>> muscles;
        /** Haftalık antrenman günü hedefi (Program tercihi); bilinmiyorsa 0 */
        public final int weeklyTarget;

        public Data(List<SetRow> rows, Map<Long, List<MuscleGroup.Link>> muscles, int weeklyTarget) {
            this.rows = rows;
            this.muscles = muscles;
            this.weeklyTarget = weeklyTarget;
        }

        /** İlk kaydın haftası; kayıt yoksa null */
        public LocalDate firstWeek() {
            long first = Long.MAX_VALUE;
            for (SetRow row : rows) first = Math.min(first, row.epochDay);
            return rows.isEmpty() ? null : WeeklyProgress.weekStart(LocalDate.ofEpochDay(first));
        }
    }

    /** Bir hareketin bir kas grubuna o haftaki katkısı */
    public static final class Contribution {
        public final String exerciseName;
        /** Setin gruba katkısı: ana kas 1, yardımcı 0,5 */
        public final double share;
        public int sets;

        Contribution(String exerciseName, double share) {
            this.exerciseName = exerciseName;
            this.share = share;
        }

        public double groupSets() {
            return sets * share;
        }
    }

    /** Bir hareketin o hafta kırılan rekorları */
    public static final class ExerciseRecords {
        public final String exerciseName;
        public final boolean bodyweight;
        public final List<Records.NewRecord> records;

        ExerciseRecords(String exerciseName, boolean bodyweight, List<Records.NewRecord> records) {
            this.exerciseName = exerciseName;
            this.bodyweight = bodyweight;
            this.records = records;
        }
    }

    /** Bir haftanın özeti */
    public static final class Week {
        public final LocalDate start;
        public int workouts;
        /** Antrenman yapılan farklı gün sayısı (haftalık hedefle kıyaslanır) */
        public int trainingDays;
        public int sets;
        public double volumeKg;
        /** Grup başına haftalık set (index = grubun sırası) */
        public final double[] groupSets = new double[MuscleGroup.values().length];
        /** Grup başına katkı veren hareketler (en çok katkı önce) */
        public final List<List<Contribution>> contributors = new ArrayList<>();
        /** Kas bilgisi olmayan hareketlerin setleri (radara girmez) */
        public int unmappedSets;
        public final List<ExerciseRecords> records = new ArrayList<>();

        Week(LocalDate start) {
            this.start = start;
        }

        public int recordCount() {
            int count = 0;
            for (ExerciseRecords r : records) count += r.records.size();
            return count;
        }
    }

    /** Önceki haftaların ortalaması */
    public static final class Average {
        /** Ortalamaya giren hafta sayısı */
        public final int weeks;
        public final double trainingDays;
        public final double sets;
        public final double volumeKg;
        public final double recordCount;
        public final double[] groupSets;

        Average(int weeks, double trainingDays, double sets, double volumeKg, double recordCount, double[] groupSets) {
            this.weeks = weeks;
            this.trainingDays = trainingDays;
            this.sets = sets;
            this.volumeKg = volumeKg;
            this.recordCount = recordCount;
            this.groupSets = groupSets;
        }
    }

    public static Week week(Data data, LocalDate weekStart) {
        Week week = new Week(weekStart);
        long from = weekStart.toEpochDay();
        long to = weekStart.plusWeeks(1).toEpochDay();
        Set<Long> workouts = new HashSet<>();
        Set<Long> days = new HashSet<>();
        Map<Long, List<Records.Entry>> before = new HashMap<>();
        Map<Long, List<Records.Entry>> current = new LinkedHashMap<>();
        Map<Long, SetRow> exercises = new HashMap<>();
        List<Map<Long, Contribution>> byGroup = new ArrayList<>();
        for (int g = 0; g < MuscleGroup.values().length; g++) byGroup.add(new LinkedHashMap<>());

        for (SetRow row : data.rows) {
            Records.Entry entry = new Records.Entry(row.weightKg, row.reps, row.epochDay, row.workoutId);
            if (row.epochDay < from) {
                listOf(before, row.exerciseId).add(entry);
                continue;
            }
            if (row.epochDay >= to) continue;
            workouts.add(row.workoutId);
            days.add(row.epochDay);
            week.sets++;
            if (row.weightKg > 0) week.volumeKg += row.weightKg * row.reps;
            listOf(current, row.exerciseId).add(entry);
            exercises.put(row.exerciseId, row);

            List<MuscleGroup.Link> links = data.muscles.get(row.exerciseId);
            double[] shares = MuscleGroup.shares(links != null ? links : Collections.emptyList());
            boolean mapped = false;
            for (int g = 0; g < shares.length; g++) {
                if (shares[g] <= 0) continue;
                mapped = true;
                week.groupSets[g] += shares[g];
                Contribution c = byGroup.get(g).get(row.exerciseId);
                if (c == null) {
                    c = new Contribution(row.exerciseName, shares[g]);
                    byGroup.get(g).put(row.exerciseId, c);
                }
                c.sets++;
            }
            if (!mapped) week.unmappedSets++;
        }
        week.workouts = workouts.size();
        week.trainingDays = days.size();
        for (Map<Long, Contribution> group : byGroup) {
            List<Contribution> list = new ArrayList<>(group.values());
            list.sort((a, b) -> Double.compare(b.groupSets(), a.groupSets()));
            week.contributors.add(list);
        }
        for (Map.Entry<Long, List<Records.Entry>> e : current.entrySet()) {
            SetRow info = exercises.get(e.getKey());
            List<Records.Entry> earlier = before.containsKey(e.getKey()) ? before.get(e.getKey()) : Collections.emptyList();
            List<Records.NewRecord> records = Records.newRecords(earlier, e.getValue(), info.bodyweight);
            if (!records.isEmpty()) week.records.add(new ExerciseRecords(info.exerciseName, info.bodyweight, records));
        }
        return week;
    }

    /** Bir önceki hafta; o hafta ilk kayıttan önceyse null */
    public static Week previous(Data data, LocalDate weekStart) {
        LocalDate first = data.firstWeek();
        LocalDate previous = weekStart.minusWeeks(1);
        if (first == null || previous.isBefore(first)) return null;
        return week(data, previous);
    }

    /**
     * Önceki `weeks` haftanın ortalaması (seçili hafta hariç). İlk kayıttan önceki haftalar
     * ortalamaya girmez (yeni başlayanın ortalaması sıfırlarla düşmesin); hiç hafta yoksa null.
     */
    public static Average average(Data data, LocalDate weekStart, int weeks) {
        LocalDate first = data.firstWeek();
        if (first == null) return null;
        int count = 0;
        double days = 0;
        double sets = 0;
        double volume = 0;
        double records = 0;
        double[] groups = new double[MuscleGroup.values().length];
        for (int i = 1; i <= weeks; i++) {
            LocalDate start = weekStart.minusWeeks(i);
            if (start.isBefore(first)) break;
            Week w = week(data, start);
            count++;
            days += w.trainingDays;
            sets += w.sets;
            volume += w.volumeKg;
            records += w.recordCount();
            for (int g = 0; g < groups.length; g++) groups[g] += w.groupSets[g];
        }
        if (count == 0) return null;
        for (int g = 0; g < groups.length; g++) groups[g] /= count;
        return new Average(count, days / count, sets / count, volume / count, records / count, groups);
    }

    /**
     * Haftalık seri: gün hedefini tutan ardışık hafta sayısı. İçinde bulunulan hafta hedefi
     * tuttuysa sayılır, henüz tutmadıysa seriyi bozmaz (hafta bitmedi).
     */
    public static int streak(Data data, LocalDate today) {
        LocalDate first = data.firstWeek();
        if (data.weeklyTarget <= 0 || first == null) return 0;
        Map<LocalDate, Set<Long>> days = new HashMap<>();
        for (SetRow row : data.rows) {
            LocalDate week = WeeklyProgress.weekStart(LocalDate.ofEpochDay(row.epochDay));
            Set<Long> set = days.get(week);
            if (set == null) {
                set = new HashSet<>();
                days.put(week, set);
            }
            set.add(row.epochDay);
        }
        LocalDate week = WeeklyProgress.weekStart(today);
        int streak = daysIn(days, week) >= data.weeklyTarget ? 1 : 0;
        for (week = week.minusWeeks(1); !week.isBefore(first); week = week.minusWeeks(1)) {
            if (daysIn(days, week) < data.weeklyTarget) break;
            streak++;
        }
        return streak;
    }

    private static int daysIn(Map<LocalDate, Set<Long>> days, LocalDate week) {
        Set<Long> set = days.get(week);
        return set == null ? 0 : set.size();
    }

    private static <T> List<T> listOf(Map<Long, List<T>> map, long key) {
        List<T> list = map.get(key);
        if (list == null) {
            list = new ArrayList<>();
            map.put(key, list);
        }
        return list;
    }
}
