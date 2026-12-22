package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Program gününde yapılacak bir hareket ve ayarları.
 * Hedef ağırlık burada saklanmaz; başlangıç ağırlığı + geçmiş kayıtlardan hesaplanır.
 */
@Entity(tableName = "program_exercises",
        foreignKeys = {
                @ForeignKey(entity = ProgramDay.class, parentColumns = "id",
                        childColumns = "programDayId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Exercise.class, parentColumns = "id",
                        childColumns = "exerciseId")
        },
        indices = {@Index("programDayId"), @Index("exerciseId")})
public class ProgramExercise {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long programDayId;

    public long exerciseId;

    /** Gün içindeki sıra */
    public int position;

    public int setCount;

    /** İdman stili: üst eşiği ve varsayılan dinlenmeyi belirler */
    @NonNull
    public TrainingStyle style = TrainingStyle.VOLUME;

    /** Kullanıcının elle verdiği alt sınır; boşsa stilin varsayılanı */
    @Nullable
    public Integer lowerBoundOverride;

    /** Ağırlık artışı (kg), ör. üst vücut 2.5, alt vücut 5 */
    public double incrementKg;

    /** Kullanıcının elle verdiği dinlenme süresi (sn); boşsa stilin varsayılanı */
    @Nullable
    public Integer restSecondsOverride;

    /** Başlangıç çalışma ağırlığı; boşsa ilk seans kalibrasyon */
    @Nullable
    public Double startWeightKg;
}
