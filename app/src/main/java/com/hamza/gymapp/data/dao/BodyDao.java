package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.StepDay;

import java.util.List;

/** Kilo/ölçü kayıtları ve günlük adım sorguları. */
@Dao
public interface BodyDao {

    @Insert
    long insert(BodyEntry entry);

    @Update
    void update(BodyEntry entry);

    @Query("DELETE FROM body_entries WHERE id = :id")
    void delete(long id);

    @Query("SELECT * FROM body_entries WHERE id = :id")
    BodyEntry findById(long id);

    /** Aynı tarihte başka kayıt var mı (günde bir kayıt kuralı) */
    @Query("SELECT id FROM body_entries WHERE userId = :userId AND date = :date LIMIT 1")
    Long findIdByDate(long userId, long date);

    /** Tüm kayıtlar, yeniden eskiye */
    @Query("SELECT * FROM body_entries WHERE userId = :userId ORDER BY date DESC")
    LiveData<List<BodyEntry>> observeAll(long userId);

    /** En son tarihli kilo (profildeki güncel kilo bununla eşitlenir); kilo girilmemişse null */
    @Query("SELECT weightKg FROM body_entries WHERE userId = :userId AND weightKg IS NOT NULL "
            + "ORDER BY date DESC LIMIT 1")
    Double latestWeight(long userId);

    @Query("UPDATE profiles SET weightKg = :weightKg WHERE userId = :userId")
    void updateProfileWeight(long userId, double weightKg);

    // --- Adımlar ---

    /** Günün satırı yoksa 0 adımla oluşturur (ardından addSteps eklenir) */
    @Query("INSERT OR IGNORE INTO step_days (userId, date, steps) VALUES (:userId, :date, 0)")
    void ensureStepDay(long userId, long date);

    /** Günün adımına ekler */
    @Query("UPDATE step_days SET steps = steps + :steps WHERE userId = :userId AND date = :date")
    void addSteps(long userId, long date, int steps);

    @Insert
    void insertStepDays(List<StepDay> days);

    @Query("SELECT * FROM step_days WHERE userId = :userId AND date >= :fromDate ORDER BY date")
    LiveData<List<StepDay>> observeStepsFrom(long userId, long fromDate);

    // --- Aktivite düzeyi için antrenman günleri ---

    @Query("SELECT date FROM workouts WHERE userId = :userId AND status = 'COMPLETED' AND date >= :fromDate")
    LiveData<List<Long>> observeCompletedDatesFrom(long userId, long fromDate);

    @Query("SELECT MIN(date) FROM workouts WHERE userId = :userId AND status = 'COMPLETED'")
    LiveData<Long> observeFirstCompletedDate(long userId);
}
