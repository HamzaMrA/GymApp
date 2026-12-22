package com.hamza.gymapp.data.dao;

import androidx.annotation.Nullable;

import com.hamza.gymapp.data.entity.TrainingStyle;

/**
 * Aktif programın bir satırı: gün + o gündeki bir hareket + hareketin adı.
 * Tablo değil, ProgramDao'daki JOIN sorgusunun sonucu (sütun adları alan adlarıyla eşleşir).
 */
public class ProgramRow {

    public long dayId;
    public int dayPosition;
    public String dayName;

    public long programExerciseId;
    public int exercisePosition;
    public int setCount;
    public TrainingStyle style;
    @Nullable
    public Integer lowerBoundOverride;
    @Nullable
    public Double startWeightKg;
    /** Ağırlık artış adımı (sonraki hedef ağırlığın hesabı için) */
    public double incrementKg;

    public long exerciseId;
    public String exerciseName;
    public boolean isBodyweight;
}
