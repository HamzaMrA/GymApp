package com.hamza.gymapp.logic.program;

/** Kullanıcının bildiği bir set: "80 kg × 8 tekrar" (başlangıç ağırlığını hesaplamak için). */
public final class KnownLift {

    public final double weightKg;
    public final int reps;

    public KnownLift(double weightKg, int reps) {
        this.weightKg = weightKg;
        this.reps = reps;
    }
}
