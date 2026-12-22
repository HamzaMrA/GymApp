package com.hamza.gymapp.data.dao;

import androidx.room.Embedded;
import androidx.room.Relation;

import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.WorkoutExercise;

import java.util.List;

/**
 * Antrenmandaki bir hareket, hareketin bilgisi ve setleri (@Relation). Setlerin sırası garanti
 * olmadığından position'a göre sıralanır.
 */
public class WorkoutExerciseWithSets {
    @Embedded
    public WorkoutExercise exercise;

    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    public Exercise info;

    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    public List<ExerciseSet> sets;
}
