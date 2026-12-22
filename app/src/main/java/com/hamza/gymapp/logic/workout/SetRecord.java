package com.hamza.gymapp.logic.workout;

/** Yapılmış bir set: ağırlık × tekrar. */
public final class SetRecord {
    public final double weightKg;
    public final int reps;

    public SetRecord(double weightKg, int reps) {
        this.weightKg = weightKg;
        this.reps = reps;
    }
}
