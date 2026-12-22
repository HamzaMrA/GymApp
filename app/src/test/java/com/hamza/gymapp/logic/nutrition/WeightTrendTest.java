package com.hamza.gymapp.logic.nutrition;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hamza.gymapp.data.entity.Goal;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Kilo eğilimi: iki 7 günlük ortalamanın kıyası ve hedefe göre öneri. */
public class WeightTrendTest {

    private static final long TODAY = 20_000;

    private static List<WeightTrend.Point> points(double previous, double current) {
        List<WeightTrend.Point> list = new ArrayList<>();
        list.add(new WeightTrend.Point(TODAY - 12, previous - 0.5));
        list.add(new WeightTrend.Point(TODAY - 9, previous + 0.5));
        list.add(new WeightTrend.Point(TODAY - 4, current + 0.4));
        list.add(new WeightTrend.Point(TODAY, current - 0.4));
        return list;
    }

    @Test
    public void tooFewEntriesGiveNoAdvice() {
        List<WeightTrend.Point> list = new ArrayList<>();
        list.add(new WeightTrend.Point(TODAY - 8, 80));
        list.add(new WeightTrend.Point(TODAY - 1, 79));
        list.add(new WeightTrend.Point(TODAY, 79.4));
        list.add(new WeightTrend.Point(TODAY - 20, 85));   // 14 günden eski: sayılmaz
        WeightTrend t = WeightTrend.of(list, TODAY);
        assertEquals(79.2, t.currentAverage, 0.001);
        assertEquals(1, t.previousCount);
        assertNull(t.weeklyChangePercent);
        assertEquals(WeightTrend.Advice.NOT_ENOUGH_DATA, t.advice(Goal.CUT));
    }

    @Test
    public void flatWeightMatchesRecompOnly() {
        WeightTrend t = WeightTrend.of(points(80, 80), TODAY);
        assertEquals(0, t.weeklyChangePercent, 0.001);
        assertEquals(WeightTrend.Advice.ON_TRACK, t.advice(Goal.RECOMP));
        assertEquals(WeightTrend.Advice.INCREASE, t.advice(Goal.BULK));
        assertEquals(WeightTrend.Advice.DECREASE, t.advice(Goal.CUT));
    }

    @Test
    public void fastLossOnCutAsksForMoreCalories() {
        // 80 → 78,8: haftada %−1,5 (aralık −1,0 … −0,5)
        WeightTrend t = WeightTrend.of(points(80, 78.8), TODAY);
        assertEquals(-1.5, t.weeklyChangePercent, 0.001);
        assertEquals(WeightTrend.Advice.INCREASE, t.advice(Goal.CUT));
        // 80 → 80,3: haftada %0,375 → kilo alarak kas hedefinde aralıkta
        assertEquals(WeightTrend.Advice.ON_TRACK, WeightTrend.of(points(80, 80.3), TODAY).advice(Goal.BULK));
    }

    @Test
    public void weeklyAveragesLeaveEmptyWeeksNull() {
        List<WeightTrend.Point> list = new ArrayList<>();
        list.add(new WeightTrend.Point(100, 80));
        list.add(new WeightTrend.Point(103, 81));
        list.add(new WeightTrend.Point(115, 79));
        list.add(new WeightTrend.Point(99, 90));    // ilk haftadan önce: sayılmaz
        Double[] weeks = WeightTrend.weeklyAverages(list, 100, 3);
        assertEquals(80.5, weeks[0], 0.001);
        assertNull(weeks[1]);
        assertEquals(79, weeks[2], 0.001);
    }
}
