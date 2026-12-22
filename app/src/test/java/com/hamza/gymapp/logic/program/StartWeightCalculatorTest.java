package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Başlangıç ağırlığı hesabı (Epley %90, artış adımına aşağı yuvarlama). */
public class StartWeightCalculatorTest {

    @Test
    public void epley() {
        assertEquals(101.333, StartWeightCalculator.epleyOneRepMax(80, 8), 0.001);
    }

    @Test
    public void singleRep_isItsOwnOneRepMax() {
        assertEquals(100.0, StartWeightCalculator.epleyOneRepMax(100, 1), 1e-9);
        // 100×1 → 1RM 100 → 5 tekrar ≈ 85,7 → %90 ≈ 77,1 → 2,5'lik adımla 75
        assertEquals(75.0, StartWeightCalculator.startWeight(new KnownLift(100, 1), 5, 2.5), 1e-9);
    }

    @Test
    public void bench80x8_volume12_gives65() {
        // 1RM ≈ 101,3 → 12 tekrar ≈ 72,4 → %90 ≈ 65,1 → 2,5'lik adımla 65
        assertEquals(65.0, StartWeightCalculator.startWeight(new KnownLift(80, 8), 12, 2.5), 1e-9);
    }

    @Test
    public void squat100x5_strength5_gives90() {
        // 5 tekrarlık setten yine 5 tekrar: çalışma ağırlığı = 100 → %90 = 90
        assertEquals(90.0, StartWeightCalculator.startWeight(new KnownLift(100, 5), 5, 5), 1e-9);
    }

    @Test
    public void roundsDownToIncrement() {
        // 120×5 → 1RM 140 → 12 tekrar 100 → %90 = 90 → 5'lik adımla 90; 2'lik adımla da 90
        assertEquals(90.0, StartWeightCalculator.startWeight(new KnownLift(120, 5), 12, 5), 1e-9);
        // 20×10 → 1RM 26,67 → 12 tekrar 19,05 → %90 17,14 → 2'lik adımla 16
        assertEquals(16.0, StartWeightCalculator.startWeight(new KnownLift(20, 10), 12, 2), 1e-9);
    }
}
