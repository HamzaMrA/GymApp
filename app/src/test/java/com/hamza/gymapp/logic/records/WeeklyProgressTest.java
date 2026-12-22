package com.hamza.gymapp.logic.records;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Haftalık gelişim serisi: hafta sınırları, en iyi değer, boş haftalar. */
public class WeeklyProgressTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9); // Çarşamba

    private static Records.Entry set(LocalDate date, double kg, int reps) {
        return new Records.Entry(kg, reps, date.toEpochDay(), 1);
    }

    @Test
    public void weekStartsOnMonday_andSeriesEndsWithThisWeek() {
        assertEquals(LocalDate.of(2026, 12, 7), WeeklyProgress.weekStart(TODAY));
        assertEquals(LocalDate.of(2026, 12, 7), WeeklyProgress.weekStart(LocalDate.of(2026, 12, 13))); // Pazar
        assertEquals(LocalDate.of(2026, 11, 23), WeeklyProgress.firstWeek(TODAY, 3));
    }

    @Test
    public void weeklyBest_weighted_takesBestOneRepMaxPerWeek_andLeavesGaps() {
        List<Records.Entry> entries = Arrays.asList(
                set(LocalDate.of(2026, 11, 23), 80, 8),   // 1. hafta: 101,3
                set(LocalDate.of(2026, 11, 26), 85, 5),   // 1. hafta: 99,2 (daha düşük)
                set(LocalDate.of(2026, 12, 8), 82.5, 8),  // 3. hafta (bu hafta): 104,5
                set(LocalDate.of(2026, 12, 8), 40, 30),   // çok yüksek tekrar: sayılmaz
                set(LocalDate.of(2026, 11, 1), 100, 5));  // pencere dışında
        Double[] values = WeeklyProgress.weeklyBest(entries, false, TODAY, 3);
        assertEquals(3, values.length);
        assertEquals(80 * (1 + 8 / 30.0), values[0], 1e-9);
        assertNull(values[1]); // o hafta kayıt yok: ara değer uydurulmaz
        assertEquals(82.5 * (1 + 8 / 30.0), values[2], 1e-9);
        assertEquals(2, WeeklyProgress.countWeeks(values));
    }

    @Test
    public void weeklyBest_bodyweight_takesMostReps() {
        List<Records.Entry> entries = Arrays.asList(
                set(LocalDate.of(2026, 12, 7), 0, 9),
                set(LocalDate.of(2026, 12, 9), 0, 12));
        Double[] values = WeeklyProgress.weeklyBest(entries, true, TODAY, 2);
        assertNull(values[0]);
        assertEquals(12.0, values[1], 1e-9);
    }
}
