package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Bir antrenman seansı. Program gününe bağlı değilse serbest antrenmandır.
 * Geriye dönük kayıtta başlangıç/bitiş saatleri boş kalır.
 */
@Entity(tableName = "workouts",
        foreignKeys = {
                @ForeignKey(entity = User.class, parentColumns = "id",
                        childColumns = "userId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = ProgramDay.class, parentColumns = "id",
                        childColumns = "programDayId", onDelete = ForeignKey.SET_NULL)
        },
        indices = {@Index("userId"), @Index("programDayId"), @Index("date")})
public class Workout {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    /** Hangi program günü yapıldı; boş = serbest antrenman */
    @Nullable
    public Long programDayId;

    /** Antrenman tarihi (1970-01-01'den beri gün sayısı, LocalDate.toEpochDay) */
    public long date;

    @NonNull
    public WorkoutStatus status = WorkoutStatus.IN_PROGRESS;

    /** Başlangıç zamanı (epoch ms); geriye dönük kayıtta boş */
    @Nullable
    public Long startedAt;

    /** Bitiş zamanı (epoch ms); devam ederken veya geriye dönük kayıtta boş */
    @Nullable
    public Long finishedAt;
}
