package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Programın bir günü (ör. "Upper A"). Günler sırayla döner: antrenman tarihinden bağımsız olarak
 * sıradaki gün önerilir.
 */
@Entity(tableName = "program_days",
        foreignKeys = @ForeignKey(entity = Program.class, parentColumns = "id",
                childColumns = "programId", onDelete = ForeignKey.CASCADE),
        indices = {@Index("programId")})
public class ProgramDay {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long programId;

    /** Kuyruktaki sıra (0, 1, 2 ...) */
    public int position;

    @NonNull
    public String name = "";
}
