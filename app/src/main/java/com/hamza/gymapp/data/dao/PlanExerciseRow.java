package com.hamza.gymapp.data.dao;

import androidx.room.Embedded;

import com.hamza.gymapp.data.entity.ProgramExercise;

/** Program gününün bir hareketi + vücut ağırlığı bilgisi (antrenman başlatılırken kullanılır). */
public class PlanExerciseRow {
    @Embedded
    public ProgramExercise plan;
    public boolean isBodyweight;
}
