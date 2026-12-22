package com.hamza.gymapp.data.dao;

import androidx.room.Embedded;

import com.hamza.gymapp.data.entity.WorkoutExercise;

/** Bir hareketin geçmiş bir antrenmandaki kaydı + o antrenmanın tarihi (sorgu sonucu). */
public class PreviousSessionRow {
    @Embedded
    public WorkoutExercise exercise;
    /** Gün numarası (LocalDate.toEpochDay) */
    public long sessionDate;
}
