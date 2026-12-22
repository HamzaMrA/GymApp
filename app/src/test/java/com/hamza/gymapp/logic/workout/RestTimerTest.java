package com.hamza.gymapp.logic.workout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hamza.gymapp.data.entity.TrainingStyle;

import org.junit.Test;

/** Dinlenme sayacı: hedef süre kuralı, geçen süre, hedefin dolması. */
public class RestTimerTest {

    private static final long START = 1_000_000L;

    @Test
    public void targetSeconds_styleDefault_custom_none_warningsOff() {
        assertEquals(Integer.valueOf(120), RestTimer.targetSeconds(null, TrainingStyle.VOLUME, true));
        assertEquals(Integer.valueOf(180), RestTimer.targetSeconds(null, TrainingStyle.HEAVY, true));
        assertEquals(Integer.valueOf(90), RestTimer.targetSeconds(90, TrainingStyle.HEAVY, true));
        // 0 = hareket için hedef yok (sadece kronometre)
        assertNull(RestTimer.targetSeconds(0, TrainingStyle.VOLUME, true));
        // Uyarılar kapalı: hiçbir harekette hedef yok
        assertNull(RestTimer.targetSeconds(90, TrainingStyle.VOLUME, false));
        assertNull(RestTimer.targetSeconds(null, TrainingStyle.VOLUME, false));
    }

    @Test
    public void elapsed_countsUpUntilStopped() {
        RestTimer timer = new RestTimer(1, START, null, 120, "Squat", null);
        assertTrue(timer.isRunning());
        assertEquals(0, timer.elapsedSeconds(START - 500));   // saat geri giderse negatif olmaz
        assertEquals(95, timer.elapsedSeconds(START + 95_400));

        RestTimer stopped = timer.stop(START + 100_000);
        assertFalse(stopped.isRunning());
        assertEquals(100, stopped.elapsedSeconds(START + 500_000));
    }

    @Test
    public void target_reachedAndAlarmTime() {
        RestTimer timer = new RestTimer(1, START, null, 120, "Squat", "Squat, 2. set");
        assertFalse(timer.isOverTarget(START + 119_999));
        assertTrue(timer.isOverTarget(START + 120_000));
        assertEquals(Long.valueOf(START + 120_000), timer.targetAt());

        RestTimer free = new RestTimer(1, START, null, null, "Squat", null);
        assertFalse(free.isOverTarget(START + 3_600_000));
        assertNull(free.targetAt());
    }

    @Test
    public void clock_formatsMinutesAndSeconds() {
        assertEquals("0:00", RestTimer.clock(0));
        assertEquals("0:09", RestTimer.clock(9));
        assertEquals("1:05", RestTimer.clock(65));
        assertEquals("12:00", RestTimer.clock(720));
        assertEquals("0:00", RestTimer.clock(-3));
    }
}
