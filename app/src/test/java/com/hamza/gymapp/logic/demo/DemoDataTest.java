package com.hamza.gymapp.logic.demo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/** Örnek veri: sanal sporcunun tekrarları ve antrenman takvimi. */
public class DemoDataTest {

    @Test
    public void sameSeed_givesSameReps() {
        DemoAthlete a = new DemoAthlete(42);
        DemoAthlete b = new DemoAthlete(42);
        for (int i = 0; i < 20; i++) {
            assertEquals(a.reps(96, 60, 12, i % 3, false), b.reps(96, 60, 12, i % 3, false));
        }
    }

    @Test
    public void reps_followWeightFatigueAndLimits() {
        DemoAthlete athlete = new DemoAthlete(1);
        for (int i = 0; i < 50; i++) {
            // Hafif ağırlık: üst eşik en fazla 1 aşılır
            int light = athlete.reps(96, 40, 12, 0, false);
            assertTrue(light >= 12 && light <= 13);
            // 1RM'e yakın ağırlık: en az 1 tekrar
            assertTrue(athlete.reps(96, 96, 12, 2, true) >= 1);
        }
        // Ağır ağırlıkta tekrar az: 96 1RM, 85 kg → Epley tersi ≈ 3
        int heavy = athlete.reps(96, 85, 12, 0, false);
        assertTrue(heavy >= 2 && heavy <= 4);
    }

    @Test
    public void oneRepMax_growsWeekly_andFirstWeightIsRounded() {
        assertTrue(DemoAthlete.oneRepMax("bench_press", 4) > DemoAthlete.oneRepMax("bench_press", 0));
        assertEquals(0, DemoAthlete.oneRepMax("unknown", 3), 1e-9);
        // 85 / (1 + 12/30) × 0,9 ≈ 54,6 → 2,5'lik adımla 52,5
        assertEquals(52.5, DemoAthlete.firstWeight(85, 12, 2.5), 1e-9);
    }

    @Test
    public void schedule_isBeforeToday_sortedAndRealistic() {
        LocalDate today = LocalDate.of(2026, 12, 9); // Çarşamba
        List<DemoSchedule.Session> sessions = DemoSchedule.sessions(today);
        LocalDate firstMonday = today.with(DayOfWeek.MONDAY).minusWeeks(DemoSchedule.WEEKS);
        assertEquals(firstMonday, sessions.get(0).date);
        int free = 0;
        int bad = 0;
        for (int i = 0; i < sessions.size(); i++) {
            DemoSchedule.Session s = sessions.get(i);
            assertTrue(s.date.isBefore(today));
            if (i > 0) assertTrue(s.date.isAfter(sessions.get(i - 1).date));
            if (s.free) free++;
            if (s.badDay) bad++;
        }
        // 8 tam hafta × 4 gün − 2 atlanan + bu hafta (Pzt, Sal) = 32; + 2 serbest
        assertEquals(34, sessions.size());
        assertEquals(2, free);
        assertEquals(2, bad);
        assertFalse(sessions.get(sessions.size() - 1).free);
    }
}
