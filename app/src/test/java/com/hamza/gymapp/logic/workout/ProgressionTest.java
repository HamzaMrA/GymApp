package com.hamza.gymapp.logic.workout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Eşik tabanlı ilerleme kuralları (Hacim: üst eşik 12, alt sınır 6; Ağır set: 8 / 4). */
public class ProgressionTest {

    /** Aynı ağırlıkla yapılmış setler */
    private static SessionRecord session(double kg, Integer planned, int upper, int lower, int... reps) {
        List<SetRecord> sets = new ArrayList<>();
        for (int r : reps) sets.add(new SetRecord(kg, r));
        return new SessionRecord(sets, planned, upper, lower);
    }

    @Test
    public void noHistory_usesStartWeight_orCalibration() {
        Progression.Result start = Progression.target(Collections.emptyList(), false, 60.0, 2.5);
        assertEquals(60.0, start.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.START, start.change);

        Progression.Result calibration = Progression.target(Collections.emptyList(), false, null, 2.5);
        assertNull(calibration.targetWeightKg);
        assertEquals(Progression.Change.CALIBRATION, calibration.change);
    }

    @Test
    public void allSetsAtUpperThreshold_increases() {
        SessionRecord last = session(60, 3, 12, 6, 12, 12, 13);
        Progression.Result r = Progression.target(Collections.singletonList(last), false, null, 2.5);
        assertEquals(62.5, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.INCREASE, r.change);
    }

    @Test
    public void oneSetBelowThreshold_keeps() {
        SessionRecord last = session(60, 3, 12, 6, 12, 12, 10);
        Progression.Result r = Progression.target(Collections.singletonList(last), false, null, 2.5);
        assertEquals(60.0, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.KEEP, r.change);
    }

    @Test
    public void fewerSetsThanPlanned_doesNotIncrease() {
        SessionRecord last = session(60, 3, 12, 6, 12, 12);
        assertEquals(Progression.Change.KEEP,
                Progression.target(Collections.singletonList(last), false, null, 2.5).change);
    }

    @Test
    public void heavyStyle_twoSetsToFailure() {
        // Ağır set, 2 set: 100 kg ile 8 ve 8 → artış; 8 ve 6 → aynı ağırlık
        SessionRecord done = session(100, 2, 8, 4, 8, 8);
        assertEquals(102.5, Progression.target(Collections.singletonList(done), false, null, 2.5).targetWeightKg, 1e-9);
        SessionRecord notYet = session(100, 2, 8, 4, 8, 6);
        assertEquals(100.0, Progression.target(Collections.singletonList(notYet), false, null, 2.5).targetWeightKg, 1e-9);
    }

    @Test
    public void firstSetTwoOrMoreBelowLowerBound_decreasesAfterOneSession() {
        // Hacim: 60 kg × 3 (alt sınır 6, 3 eksik) → 54 → 2,5'lik adımla 52,5
        SessionRecord volume = session(60, 3, 12, 6, 3, 3, 2);
        Progression.Result r = Progression.target(Collections.singletonList(volume), false, null, 2.5);
        assertEquals(52.5, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.DECREASE, r.change);

        // Ağır set: 100 kg × 2 (alt sınır 4, 2 eksik); önceki seans iyi olsa da düşer
        SessionRecord heavy = session(100, 2, 8, 4, 2, 2);
        SessionRecord okBefore = session(100, 2, 8, 4, 6, 5);
        assertEquals(90.0, Progression.target(Arrays.asList(heavy, okBefore), false, null, 2.5).targetWeightKg, 1e-9);
    }

    @Test
    public void firstSetOneBelowLowerBoundTwice_atSameWeight_decreases() {
        SessionRecord last = session(100, 3, 12, 6, 5, 4, 4);
        SessionRecord previous = session(100, 3, 12, 6, 5, 5, 4);
        Progression.Result r = Progression.target(Arrays.asList(last, previous), false, null, 2.5);
        assertEquals(90.0, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.DECREASE, r.change);
    }

    @Test
    public void decrease_roundsDownToIncrement() {
        // 62,5 × 0,9 = 56,25 → 5'lik adımla 55
        SessionRecord last = session(62.5, 3, 12, 6, 4, 4, 4);
        assertEquals(55.0, Progression.target(Collections.singletonList(last), false, null, 5).targetWeightKg, 1e-9);
    }

    @Test
    public void firstSetOneBelowLowerBound_onceOrAtDifferentWeights_keeps() {
        SessionRecord last = session(100, 3, 12, 6, 5, 4, 4);
        assertEquals(Progression.Change.KEEP,
                Progression.target(Collections.singletonList(last), false, null, 2.5).change);

        SessionRecord okBefore = session(100, 3, 12, 6, 8, 7, 6);
        assertEquals(Progression.Change.KEEP,
                Progression.target(Arrays.asList(last, okBefore), false, null, 2.5).change);

        // Önceki seans başka ağırlıkla: 1 eksik tekrar için aynı ağırlıkta iki seans gerekir
        SessionRecord lighterBefore = session(97.5, 3, 12, 6, 5, 5, 4);
        assertEquals(Progression.Change.KEEP,
                Progression.target(Arrays.asList(last, lighterBefore), false, null, 2.5).change);
    }

    @Test
    public void afterDecrease_oneBelowAtNewWeight_keeps() {
        // 60 × 3 → 52,5'e düşüldü; 52,5 × 5 (1 eksik) tek başına yeni düşüş getirmez
        SessionRecord afterDrop = session(52.5, 3, 12, 6, 5, 5, 4);
        SessionRecord beforeDrop = session(60, 3, 12, 6, 3, 3, 2);
        Progression.Result r = Progression.target(Arrays.asList(afterDrop, beforeDrop), false, null, 2.5);
        assertEquals(52.5, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.KEEP, r.change);
    }

    @Test
    public void bodyweight_neverChangesWeight_givesTipAtThreshold() {
        SessionRecord atUpper = session(0, 3, 12, 6, 12, 12, 12);
        Progression.Result r = Progression.target(Collections.singletonList(atUpper), true, 0.0, 2.5);
        assertEquals(0.0, r.targetWeightKg, 1e-9);
        assertEquals(Progression.Change.KEEP, r.change);
        assertTrue(r.addWeightTip);

        // Kullanıcı zincirle 10 kg eklemişse o korunur; eşiğe ulaşılmadıysa bilgi yok
        SessionRecord withChain = session(10, 3, 12, 6, 9, 8, 8);
        Progression.Result r2 = Progression.target(Collections.singletonList(withChain), true, 0.0, 2.5);
        assertEquals(10.0, r2.targetWeightKg, 1e-9);
        assertFalse(r2.addWeightTip);

        // İki seans alt sınırın altında olsa da düşüş yok
        SessionRecord low = session(0, 3, 12, 6, 3, 3, 2);
        assertEquals(0.0, Progression.target(Arrays.asList(low, low), true, 0.0, 2.5).targetWeightKg, 1e-9);
    }

    @Test
    public void bodyweight_noHistory_startsAtZero() {
        Progression.Result r = Progression.target(Collections.emptyList(), true, null, 2.5);
        assertEquals(0.0, r.targetWeightKg, 1e-9);
    }

    @Test
    public void freeExercise_withoutPlannedSets_needsOneSet() {
        SessionRecord free = session(20, null, 12, 6, 12);
        assertEquals(Progression.Change.INCREASE,
                Progression.target(Collections.singletonList(free), false, null, 2).change);
    }
}
