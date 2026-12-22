package com.hamza.gymapp.logic.steps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

/** Adım sayacı okumaları arasındaki farkın günlere bölünmesi. */
public class StepSplitTest {

    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

    private static long at(LocalDate day, int hour) {
        return LocalDateTime.of(day, java.time.LocalTime.of(hour, 0)).toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    @Test
    public void sameDayDifference() {
        Map<Long, Integer> r = StepSplit.split(5_000, at(DAY, 9), 6_200, at(DAY, 12), 0, ZONE);
        assertEquals(1, r.size());
        assertEquals(Integer.valueOf(1_200), r.get(DAY.toEpochDay()));
    }

    @Test
    public void noNewStepsGivesNothing() {
        assertTrue(StepSplit.split(5_000, at(DAY, 9), 5_000, at(DAY, 12), 0, ZONE).isEmpty());
    }

    @Test
    public void splitAcrossMidnightByTime() {
        // 18:00 → ertesi gün 06:00: 6 saat + 6 saat
        Map<Long, Integer> r = StepSplit.split(1_000, at(DAY, 18), 2_200, at(DAY.plusDays(1), 6), 0, ZONE);
        assertEquals(Integer.valueOf(600), r.get(DAY.toEpochDay()));
        assertEquals(Integer.valueOf(600), r.get(DAY.plusDays(1).toEpochDay()));
    }

    @Test
    public void rebootCountsFromBoot() {
        // Sayaç küçüldü: telefon dün 22:00'de yeniden başladı; aralık açılıştan başlar (2 + 8 saat)
        Map<Long, Integer> r = StepSplit.split(9_000, at(DAY, 12), 1_000, at(DAY.plusDays(1), 8),
                at(DAY, 22), ZONE);
        assertEquals(Integer.valueOf(200), r.get(DAY.toEpochDay()));
        assertEquals(Integer.valueOf(800), r.get(DAY.plusDays(1).toEpochDay()));
    }
}
