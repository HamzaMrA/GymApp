package com.hamza.gymapp.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Hareket–kas bağlantısı (çoktan çoğa). Bir hareket birden çok kası çalıştırır;
 * isPrimary ana kası (haftalık sette 1 set) ve yardımcı kası (0.5 set) ayırır.
 */
@Entity(tableName = "exercise_muscles",
        primaryKeys = {"exerciseId", "muscleId"},
        foreignKeys = {
                @ForeignKey(entity = Exercise.class, parentColumns = "id",
                        childColumns = "exerciseId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Muscle.class, parentColumns = "id",
                        childColumns = "muscleId", onDelete = ForeignKey.CASCADE)
        },
        indices = {@Index("muscleId")})
public class ExerciseMuscle {

    public long exerciseId;

    public int muscleId;

    /** true = ana kas, false = yardımcı kas */
    public boolean isPrimary;
}
