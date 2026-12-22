package com.hamza.gymapp.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;

/** Kullanıcının bir gündeki toplam adımı (adım sensöründen, uygulama açıkken güncellenir). */
@Entity(tableName = "step_days",
        primaryKeys = {"userId", "date"},
        foreignKeys = @ForeignKey(entity = User.class, parentColumns = "id",
                childColumns = "userId", onDelete = ForeignKey.CASCADE))
public class StepDay {

    public long userId;

    /** Tarih (epoch günü) */
    public long date;

    public int steps;
}
