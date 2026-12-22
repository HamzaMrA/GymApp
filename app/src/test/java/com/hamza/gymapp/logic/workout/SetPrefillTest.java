package com.hamza.gymapp.logic.workout;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** Setlerin hazır değerleri. */
public class SetPrefillTest {

    private static final SessionRecord LAST = new SessionRecord(
            Arrays.asList(new SetRecord(60, 11), new SetRecord(60, 9)), 3, 12, 6);

    @Test
    public void sameWeight_copiesLastSessionReps_restGetUpperThreshold() {
        List<SetRecord> sets = SetPrefill.prefill(3, 60.0, 12, LAST);
        assertEquals(60.0, sets.get(0).weightKg, 1e-9);
        assertEquals(11, sets.get(0).reps);
        assertEquals(9, sets.get(1).reps);
        assertEquals(12, sets.get(2).reps); // geçen seansta 3. set yoktu
    }

    @Test
    public void changedWeight_usesUpperThreshold() {
        List<SetRecord> sets = SetPrefill.prefill(2, 62.5, 12, LAST);
        assertEquals(62.5, sets.get(1).weightKg, 1e-9);
        assertEquals(12, sets.get(0).reps);
        assertEquals(12, sets.get(1).reps);
    }

    @Test
    public void calibration_weightZero() {
        List<SetRecord> sets = SetPrefill.prefill(2, null, 8, null);
        assertEquals(0.0, sets.get(0).weightKg, 1e-9);
        assertEquals(8, sets.get(0).reps);
    }

    @Test
    public void freeSetCount() {
        assertEquals(2, SetPrefill.freeSetCount(LAST));
        assertEquals(SetPrefill.DEFAULT_FREE_SETS, SetPrefill.freeSetCount(null));
    }
}
