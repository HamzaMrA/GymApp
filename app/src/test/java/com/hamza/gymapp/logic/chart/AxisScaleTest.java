package com.hamza.gymapp.logic.chart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Grafik ekseni: yuvarlak adımlar ve verinin eksene sığması. */
public class AxisScaleTest {

    @Test
    public void niceStep_roundsUpToOneTwoTwoAndHalfFive() {
        assertEquals(1, AxisScale.niceStep(0.8), 1e-9);
        assertEquals(2, AxisScale.niceStep(1.6), 1e-9);
        assertEquals(2.5, AxisScale.niceStep(2.2), 1e-9);
        assertEquals(5, AxisScale.niceStep(3.1), 1e-9);
        assertEquals(10, AxisScale.niceStep(7), 1e-9);
        assertEquals(20, AxisScale.niceStep(13), 1e-9);
    }

    @Test
    public void scale_coversDataWithRoundTicks() {
        AxisScale s = AxisScale.of(97.3, 112.8, 5, 0);
        assertEquals(5, s.step, 1e-9);
        assertEquals(95, s.min, 1e-9);
        assertEquals(115, s.max, 1e-9);
        assertEquals(5, s.tickCount());
        assertEquals(0, s.fraction(95), 1e-9);
        assertEquals(1, s.fraction(115), 1e-9);
    }

    @Test
    public void scale_singleValueAndMinStep() {
        AxisScale single = AxisScale.of(100, 100, 4, 0);
        assertTrue(single.min < 100 && single.max > 100);
        // Tekrarlar tam sayı: adım 1'in altına inmez
        AxisScale reps = AxisScale.of(8, 10, 4, 1);
        assertEquals(1, reps.step, 1e-9);
        assertEquals(8, reps.min, 1e-9);
        assertEquals(10, reps.max, 1e-9);
    }
}
