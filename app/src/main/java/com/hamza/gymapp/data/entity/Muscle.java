package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Kas (wger API'deki kaslar). Hareket detayında ana ve yardımcı kaslar olarak gösterilir. */
@Entity(tableName = "muscles")
public class Muscle {

    /** wger'deki kas id'si (otomatik üretilmez) */
    @PrimaryKey
    public int id;

    /** Ekranda gösterilen Türkçe ad (gömülü veriden; ör. "Göğüs") */
    @NonNull
    public String name = "";
}
