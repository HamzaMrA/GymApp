package com.hamza.gymapp.data.entity;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Bir günün kilo ve vücut ölçüsü kaydı (kullanıcı başına günde en fazla bir satır).
 * Alanlar ayrı ayrı boş olabilir: sadece kilo veya sadece bel ölçüsü girilebilir.
 */
@Entity(tableName = "body_entries",
        foreignKeys = @ForeignKey(entity = User.class, parentColumns = "id",
                childColumns = "userId", onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"userId", "date"}, unique = true)})
public class BodyEntry {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    /** Tarih (epoch günü) */
    public long date;

    @Nullable
    public Double weightKg;

    /** Bel, göğüs ve kol çevresi (cm) */
    @Nullable
    public Double waistCm;

    @Nullable
    public Double chestCm;

    @Nullable
    public Double armCm;
}
