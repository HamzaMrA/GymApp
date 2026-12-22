package com.hamza.gymapp.data.dao;

import androidx.annotation.Nullable;

/** Kütüphane listesinin bir satırı (sorgu sonucu; tablo değil). */
public class ExerciseListItem {

    public long id;
    public String name;
    public String category;
    @Nullable
    public String thumbnailUrl;
}
