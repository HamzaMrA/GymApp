package com.hamza.gymapp.logic.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hamza.gymapp.logic.records.Records;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Haftalık rapor: hafta özeti, kas grupları, rekorlar, ortalama ve seri. */
public class WeeklyReportTest {

    private static final long BENCH = 1;
    private static final long SQUAT = 2;
    private static final long UNKNOWN = 3;
    /** Pazartesi */
    private static final LocalDate WEEK = LocalDate.of(2026, 12, 7);

    private static Map<Long, List<MuscleGroup.Link>> muscles() {
        Map<Long, List<MuscleGroup.Link>> map = new HashMap<>();
        map.put(BENCH, Arrays.asList(new MuscleGroup.Link(4, true), new MuscleGroup.Link(5, false)));
        map.put(SQUAT, Arrays.asList(new MuscleGroup.Link(10, true), new MuscleGroup.Link(8, true)));
        return map;
    }

    private static WeeklyReport.SetRow set(long workoutId, LocalDate date, long exerciseId, double kg, int reps) {
        String name = exerciseId == BENCH ? "Bench Press" : exerciseId == SQUAT ? "Squat" : "Bilinmeyen";
        return new WeeklyReport.SetRow(workoutId, date.toEpochDay(), exerciseId, name, false, kg, reps);
    }

    @Test
    public void week_countsWorkoutsDaysSetsVolumeAndMuscleGroups() {
        List<WeeklyReport.SetRow> rows = Arrays.asList(
                set(1, WEEK.minusDays(3), BENCH, 80, 8),   // önceki hafta: sayılmaz
                set(2, WEEK, BENCH, 80, 8),
                set(2, WEEK, BENCH, 80, 7),
                set(3, WEEK, SQUAT, 100, 5),               // aynı gün ikinci antrenman
                set(4, WEEK.plusDays(2), UNKNOWN, 20, 10), // kas bilgisi yok
                set(5, WEEK.plusDays(7), SQUAT, 100, 5));  // sonraki hafta: sayılmaz
        WeeklyReport.Week week = WeeklyReport.week(new WeeklyReport.Data(rows, muscles(), 3), WEEK);
        assertEquals(3, week.workouts);
        assertEquals(2, week.trainingDays);
        assertEquals(4, week.sets);
        assertEquals(80 * 8 + 80 * 7 + 100 * 5 + 20 * 10, week.volumeKg, 1e-9);
        assertEquals(2.0, week.groupSets[MuscleGroup.CHEST.ordinal()], 1e-9);
        assertEquals(1.0, week.groupSets[MuscleGroup.TRICEPS.ordinal()], 1e-9);  // 2 set × 0,5
        assertEquals(1.0, week.groupSets[MuscleGroup.QUADS.ordinal()], 1e-9);
        assertEquals(1.0, week.groupSets[MuscleGroup.GLUTES.ordinal()], 1e-9);
        assertEquals(1, week.unmappedSets);
        assertEquals("Bench Press", week.contributors.get(MuscleGroup.TRICEPS.ordinal()).get(0).exerciseName);
        assertEquals(2, week.contributors.get(MuscleGroup.TRICEPS.ordinal()).get(0).sets);
    }

    @Test
    public void week_recordsComparedWithEarlierWeeks_firstRecordIsNot() {
        List<WeeklyReport.SetRow> rows = Arrays.asList(
                set(1, WEEK.minusWeeks(1), BENCH, 80, 8),
                set(2, WEEK, BENCH, 82.5, 8),  // 1RM + ağırlık rekoru
                set(2, WEEK, SQUAT, 100, 5));  // ilk kayıt: rekor değil
        WeeklyReport.Week week = WeeklyReport.week(new WeeklyReport.Data(rows, muscles(), 3), WEEK);
        assertEquals(1, week.records.size());
        assertEquals("Bench Press", week.records.get(0).exerciseName);
        assertEquals(2, week.recordCount());
        assertEquals(Records.Type.ONE_REP_MAX, week.records.get(0).records.get(0).type);
    }

    @Test
    public void average_skipsWeeksBeforeFirstRecord() {
        List<WeeklyReport.SetRow> rows = Arrays.asList(
                set(1, WEEK.minusWeeks(2), BENCH, 80, 8),
                set(1, WEEK.minusWeeks(2), BENCH, 80, 8),
                set(2, WEEK.minusWeeks(1), BENCH, 80, 8),
                set(3, WEEK, BENCH, 80, 8));
        WeeklyReport.Data data = new WeeklyReport.Data(rows, muscles(), 3);
        // 4 hafta istendi ama kayıtlar 2 hafta önce başladı: (2 + 1) / 2
        WeeklyReport.Average average = WeeklyReport.average(data, WEEK, 4);
        assertEquals(2, average.weeks);
        assertEquals(1.5, average.sets, 1e-9);
        assertEquals(1.5, average.groupSets[MuscleGroup.CHEST.ordinal()], 1e-9);
        assertNull(WeeklyReport.average(data, WEEK.minusWeeks(2), 4));
        assertNull(WeeklyReport.previous(data, WEEK.minusWeeks(2)));
        assertEquals(1, WeeklyReport.previous(data, WEEK).sets);
    }

    @Test
    public void streak_countsWeeksMeetingTarget_currentWeekDoesNotBreak() {
        List<WeeklyReport.SetRow> rows = new ArrayList<>();
        // Hedef haftada 2 gün. 4 hafta önce: 1 gün (tutmadı); 3, 2, 1 hafta önce: 2 gün (tuttu)
        rows.add(set(1, WEEK.minusWeeks(4), BENCH, 80, 8));
        long id = 2;
        for (int w = 3; w >= 1; w--) {
            rows.add(set(id++, WEEK.minusWeeks(w), BENCH, 80, 8));
            rows.add(set(id++, WEEK.minusWeeks(w).plusDays(2), SQUAT, 100, 5));
        }
        LocalDate today = WEEK.plusDays(1);
        // Bu hafta henüz 1 gün: seri bozulmaz, sayılmaz
        rows.add(set(id++, WEEK, BENCH, 80, 8));
        assertEquals(3, WeeklyReport.streak(new WeeklyReport.Data(rows, muscles(), 2), today));
        // Bu hafta 2. gün: seriye eklenir
        rows.add(set(id, today, SQUAT, 100, 5));
        assertEquals(4, WeeklyReport.streak(new WeeklyReport.Data(rows, muscles(), 2), today));
        // Hedef bilinmiyor veya kayıt yok: seri 0
        assertEquals(0, WeeklyReport.streak(new WeeklyReport.Data(rows, muscles(), 0), today));
        assertEquals(0, WeeklyReport.streak(new WeeklyReport.Data(Collections.emptyList(), muscles(), 2), today));
    }
}
