package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.hamza.gymapp.data.entity.Profile;

/** Profil tablosu sorguları. */
@Dao
public interface ProfileDao {

    /** Profil yoksa ekler, varsa günceller (kurulum ve düzenleme aynı metodu kullanır). */
    @Upsert
    void upsert(Profile profile);

    /** Arka plan thread'inde çağrılır; profil yoksa null. */
    @Query("SELECT * FROM profiles WHERE userId = :userId")
    Profile findByUserId(long userId);

    /** Sadece haftalık gün sayısını yazar (diğer alanlara dokunmaz). */
    @Query("UPDATE profiles SET weeklyDaysEstimate = :days WHERE userId = :userId")
    void updateWeeklyDays(long userId, int days);

    /** Profili LiveData olarak izler. */
    @Query("SELECT * FROM profiles WHERE userId = :userId")
    LiveData<Profile> observeByUserId(long userId);

    /** Hatırlatıcı ayarları: tercih edilen günler ve "X gündür antrenman yok" eşiği */
    @Query("UPDATE profiles SET preferredDaysMask = :mask, inactivityReminderDays = :inactivityDays "
            + "WHERE userId = :userId")
    void updateReminders(long userId, int mask, int inactivityDays);
}
