package com.hamza.gymapp.data.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Alt sınır kuralı: üst eşiğin yarısı, yukarı yuvarlanır. */
public class TrainingStyleTest {

    @Test
    public void defaultLowerBound_isHalfRoundedUp() {
        assertEquals(6, TrainingStyle.VOLUME.defaultLowerBound());   // 12 → 6
        assertEquals(4, TrainingStyle.HEAVY.defaultLowerBound());    // 8 → 4
        assertEquals(3, TrainingStyle.STRENGTH.defaultLowerBound()); // 5 → 3
    }

    @Test
    public void lowerBound_usesOverrideWhenPresent() {
        assertEquals(6, TrainingStyle.VOLUME.lowerBound(null));
        assertEquals(8, TrainingStyle.VOLUME.lowerBound(8));
    }

    @Test
    public void fromUpperThreshold_findsStyle_orVolume() {
        assertEquals(TrainingStyle.VOLUME, TrainingStyle.fromUpperThreshold(12));
        assertEquals(TrainingStyle.HEAVY, TrainingStyle.fromUpperThreshold(8));
        assertEquals(TrainingStyle.STRENGTH, TrainingStyle.fromUpperThreshold(5));
        assertEquals(TrainingStyle.VOLUME, TrainingStyle.fromUpperThreshold(10));
    }
}
