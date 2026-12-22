package com.hamza.gymapp.logic.program;

/**
 * Bilinen bir setten başlangıç çalışma ağırlığı hesabı.
 *
 * 1) Epley formülüyle tahmini 1 tekrar maksimumu (1RM): ağırlık × (1 + tekrar / 30)
 * 2) Hedef tekrar için çalışma ağırlığı: 1RM / (1 + hedef tekrar / 30)
 * 3) Temkinli başlangıç: bunun %90'ı, artış adımına aşağı yuvarlanır
 *
 * Örnek: bench 80 kg × 8 → 1RM ≈ 101,3 → 12 tekrar için ≈ 72,4 → %90 ≈ 65,1 → 65 kg.
 */
public final class StartWeightCalculator {

    /** İlk seanslar rahat geçsin diye hesaplanan ağırlığın %90'ıyla başlanır */
    public static final double START_FACTOR = 0.9;

    /** Kayan nokta hatası (64.99999…) yüzünden bir adım aşağı yuvarlanmasın */
    private static final double EPSILON = 1e-9;

    private StartWeightCalculator() {
    }

    /** Tek tekrarlık set zaten 1RM'dir; formül 1 tekrarda ~%3 fazla verdiği için uygulanmaz. */
    public static double epleyOneRepMax(double weightKg, int reps) {
        if (reps <= 1) return weightKg;
        return weightKg * (1 + reps / 30.0);
    }

    public static double workingWeight(double oneRepMax, int targetReps) {
        if (targetReps <= 1) return oneRepMax;
        return oneRepMax / (1 + targetReps / 30.0);
    }

    /** Bilinen setten, hedef tekrara göre başlangıç ağırlığı (artış adımına aşağı yuvarlanmış). */
    public static double startWeight(KnownLift lift, int targetReps, double incrementKg) {
        double raw = workingWeight(epleyOneRepMax(lift.weightKg, lift.reps), targetReps) * START_FACTOR;
        double rounded = Math.floor(raw / incrementKg + EPSILON) * incrementKg;
        return Math.max(rounded, 0);
    }
}
