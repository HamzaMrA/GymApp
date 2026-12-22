package com.hamza.gymapp.data.entity;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Antrenmanda yapılan bir hareket. Antrenman anındaki plan buraya kopyalanır:
 * program sonradan değişse de eski seansların puanı değişmez.
 */
@Entity(tableName = "workout_exercises",
        foreignKeys = {
                @ForeignKey(entity = Workout.class, parentColumns = "id",
                        childColumns = "workoutId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Exercise.class, parentColumns = "id",
                        childColumns = "exerciseId"),
                @ForeignKey(entity = ProgramExercise.class, parentColumns = "id",
                        childColumns = "programExerciseId", onDelete = ForeignKey.SET_NULL)
        },
        indices = {@Index("workoutId"), @Index("exerciseId"), @Index("programExerciseId")})
public class WorkoutExercise {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long workoutId;

    public long exerciseId;

    /** Plandaki karşılığı; boş = plan dışı hareket (serbest antrenman vb.) */
    @Nullable
    public Long programExerciseId;

    /** Antrenman içindeki sıra */
    public int position;

    // --- Planın antrenman anındaki kopyası (plan dışı harekette hepsi boş) ---

    @Nullable
    public Integer plannedSets;

    @Nullable
    public Double targetWeightKg;

    @Nullable
    public Integer upperThreshold;

    @Nullable
    public Integer lowerBound;
}
