package com.hamza.gymapp.data.entity;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Bir set kaydı. Set sırası saklanır; ilerleme hesabında geçen seansın aynı sıradaki setiyle
 * kıyaslanır.
 */
@Entity(tableName = "sets",
        foreignKeys = @ForeignKey(entity = WorkoutExercise.class, parentColumns = "id",
                childColumns = "workoutExerciseId", onDelete = ForeignKey.CASCADE),
        indices = {@Index("workoutExerciseId")})
public class ExerciseSet {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long workoutExerciseId;

    /** Hareket içindeki set sırası (0, 1, 2 ...) */
    public int position;

    public double weightKg;

    public int reps;

    /** Kullanıcı ✓ işaretledi mi (hazır doldurulmuş set ✓ olana kadar yapılmamış sayılır) */
    public boolean done;

    /** ✓ zamanı (epoch ms); geriye dönük kayıtta boş */
    @Nullable
    public Long doneAt;
}
