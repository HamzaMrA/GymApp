package com.hamza.gymapp.data.dao;

/** Rekor hesabı için bir set: ağırlık, tekrar ve yapıldığı antrenman (sorgu sonucu; tablo değil). */
public class RecordSetRow {
    public double weightKg;
    public int reps;
    /** Antrenman tarihi (gün numarası) */
    public long date;
    public long workoutId;
}
