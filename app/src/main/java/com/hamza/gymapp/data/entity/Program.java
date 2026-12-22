package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Kullanıcının antrenman programı. Program silinmez, arşivlenir (isActive = false):
 * eski antrenmanlar hangi programla yapıldığını kaybetmez.
 */
@Entity(tableName = "programs",
        foreignKeys = @ForeignKey(entity = User.class, parentColumns = "id",
                childColumns = "userId", onDelete = ForeignKey.CASCADE),
        indices = {@Index("userId")})
public class Program {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name = "";

    @NonNull
    public SplitType splitType = SplitType.FULL_BODY;

    /** Kullanıcının şu an uyguladığı program mı */
    public boolean isActive;

    public long createdAt;
}
