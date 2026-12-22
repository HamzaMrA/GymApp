package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

/**
 * Kullanıcının profili (kullanıcı başına bir satır).
 * Program üretimi ve kalori hesabı bu bilgileri kullanır.
 */
@Entity(tableName = "profiles",
        foreignKeys = @ForeignKey(entity = User.class, parentColumns = "id",
                childColumns = "userId", onDelete = ForeignKey.CASCADE))
public class Profile {

    /** Birincil anahtar = kullanıcı id'si (bire bir ilişki) */
    @PrimaryKey
    public long userId;

    /** Doğum yılı: yaş zamanla değiştiği için yaş yerine bu saklanır */
    public int birthYear;

    @NonNull
    public Sex sex = Sex.MALE;

    public int heightCm;

    /** Güncel kilo (kg) */
    public double weightKg;

    @NonNull
    public Experience experience = Experience.BEGINNER;

    /** Haftalık antrenman günü hedefi (1–7); "Program tercihi" ekranında seçilir, biçimden bağımsız */
    public int weeklyDaysEstimate;

    @NonNull
    public Goal goal = Goal.RECOMP;

    @NonNull
    public Focus focus = Focus.HYPERTROPHY;

    /** Hatırlatıcı: tercih edilen günler bit maskesi (Pzt = 1, Sal = 2, Çar = 4 ...); 0 = seçilmedi */
    public int preferredDaysMask;

    /** Hatırlatıcı: kaç gün antrenman olmazsa "X gündür antrenman yok" bildirimi gider; 0 = kapalı */
    public int inactivityReminderDays;
}
