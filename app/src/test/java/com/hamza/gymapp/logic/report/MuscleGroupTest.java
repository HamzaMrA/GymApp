package com.hamza.gymapp.logic.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Kas grupları: kasların gruplanması ve bir setin gruplara katkısı. */
public class MuscleGroupTest {

    @Test
    public void wgerMusclesMapToGroups() {
        assertEquals(MuscleGroup.BACK, MuscleGroup.ofMuscle(9));     // trapez
        assertEquals(MuscleGroup.BICEPS, MuscleGroup.ofMuscle(13));  // brachialis
        assertEquals(MuscleGroup.CALVES, MuscleGroup.ofMuscle(15));  // soleus
        assertEquals(MuscleGroup.ABS, MuscleGroup.ofMuscle(3));      // serratus
        assertNull(MuscleGroup.ofMuscle(99));
    }

    @Test
    public void shares_primaryOneSecondaryHalf_groupAtMostOne() {
        // Bench Press: göğüs ana, omuz + triceps yardımcı
        double[] bench = MuscleGroup.shares(Arrays.asList(
                new MuscleGroup.Link(4, true), new MuscleGroup.Link(2, false), new MuscleGroup.Link(5, false)));
        assertEquals(1.0, bench[MuscleGroup.CHEST.ordinal()], 1e-9);
        assertEquals(0.5, bench[MuscleGroup.SHOULDERS.ordinal()], 1e-9);
        assertEquals(0.5, bench[MuscleGroup.TRICEPS.ordinal()], 1e-9);
        assertEquals(0, bench[MuscleGroup.QUADS.ordinal()], 1e-9);
        // Kanat ana + trapez yardımcı: ikisi de Sırt, set Sırt'ı 1 sayar (1,5 değil)
        double[] row = MuscleGroup.shares(Arrays.asList(new MuscleGroup.Link(12, true), new MuscleGroup.Link(9, false)));
        assertEquals(1.0, row[MuscleGroup.BACK.ordinal()], 1e-9);
        assertEquals(0, MuscleGroup.shares(Collections.emptyList())[MuscleGroup.BACK.ordinal()], 1e-9);
    }
}
