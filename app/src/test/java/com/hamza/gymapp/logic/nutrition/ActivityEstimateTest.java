package com.hamza.gymapp.logic.nutrition;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Aktivite düzeyi: kayıtlardan ölçülen veya tahmin edilen antrenman günü + adım düzeltmesi. */
public class ActivityEstimateTest {

    private static final long TODAY = 20_000;

    @Test
    public void levelsFromTrainingDays() {
        assertEquals(ActivityLevel.SEDENTARY, ActivityLevel.fromTrainingDays(0));
        assertEquals(ActivityLevel.LIGHT, ActivityLevel.fromTrainingDays(2));
        assertEquals(ActivityLevel.MODERATE, ActivityLevel.fromTrainingDays(3));
        assertEquals(ActivityLevel.MODERATE, ActivityLevel.fromTrainingDays(5));
        assertEquals(ActivityLevel.HIGH, ActivityLevel.fromTrainingDays(6));
    }

    @Test
    public void shortHistoryUsesProfileEstimate() {
        List<Long> dates = List.of(TODAY - 1, TODAY - 3, TODAY - 5);
        ActivityEstimate e = ActivityEstimate.of(dates, TODAY - 10, 2, Collections.emptyMap(), TODAY);
        assertFalse(e.measured);
        assertEquals(2, e.trainingDaysPerWeek, 0.001);
        assertEquals(ActivityLevel.LIGHT, e.level);
    }

    @Test
    public void longHistoryIsMeasured() {
        // 28 günde 14 farklı gün (biri aynı gün iki antrenman) → haftada 3,5
        List<Long> dates = new ArrayList<>();
        for (int i = 0; i < 14; i++) dates.add(TODAY - 2L * i);
        dates.add(TODAY);
        ActivityEstimate e = ActivityEstimate.of(dates, TODAY - 60, 6, Collections.emptyMap(), TODAY);
        assertTrue(e.measured);
        assertEquals(3.5, e.trainingDaysPerWeek, 0.001);
        assertEquals(ActivityLevel.MODERATE, e.level);
    }

    @Test
    public void windowStartsAtFirstWorkout() {
        // İlk antrenman 20 gün önce: pencere 21 gün; 9 gün → haftada 3
        List<Long> dates = new ArrayList<>();
        for (int i = 0; i < 9; i++) dates.add(TODAY - 20 + 2L * i);
        ActivityEstimate e = ActivityEstimate.of(dates, TODAY - 20, 1, Collections.emptyMap(), TODAY);
        assertTrue(e.measured);
        assertEquals(3.0, e.trainingDaysPerWeek, 0.001);
    }

    @Test
    public void stepsShiftLevelOnlyWithEnoughDays() {
        Map<Long, Integer> steps = new HashMap<>();
        steps.put(TODAY, 20_000);              // bugün sayılmaz
        steps.put(TODAY - 1, 12_000);
        steps.put(TODAY - 2, 11_000);
        assertNull(ActivityEstimate.averageSteps(steps, TODAY));
        steps.put(TODAY - 5, 13_000);
        ActivityEstimate active = ActivityEstimate.of(List.of(), null, 4, steps, TODAY);
        assertEquals(Integer.valueOf(12_000), active.averageSteps);
        assertEquals(ActivityLevel.HIGH, active.level);

        Map<Long, Integer> few = new HashMap<>();
        for (int i = 1; i <= 4; i++) few.put(TODAY - i, 3_000);
        assertEquals(ActivityLevel.SEDENTARY, ActivityEstimate.of(List.of(), null, 1, few, TODAY).level);
    }
}
