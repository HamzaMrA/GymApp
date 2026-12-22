package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.hamza.gymapp.data.entity.Program;
import com.hamza.gymapp.data.entity.ProgramDay;
import com.hamza.gymapp.data.entity.ProgramExercise;

import java.util.List;

/** Program, gün ve program hareketi sorguları. */
@Dao
public interface ProgramDao {

    /** Kullanıcının tüm programlarını arşivler (silmez); yenisi eklenmeden önce çağrılır. */
    @Query("UPDATE programs SET isActive = 0 WHERE userId = :userId")
    void deactivateAll(long userId);

    @Insert
    long insertProgram(Program program);

    @Insert
    long insertDay(ProgramDay day);

    @Insert
    void insertExercises(List<ProgramExercise> exercises);

    /** Kullanıcının aktif programı; yoksa null. */
    @Query("SELECT * FROM programs WHERE userId = :userId AND isActive = 1 LIMIT 1")
    LiveData<Program> observeActive(long userId);

    /**
     * Aktif programın tüm günleri ve hareketleri, sırasıyla. Dört tablo JOIN ile birleştirilir:
     * programs → program_days → program_exercises → exercises (hareket adı için).
     */
    @Query("SELECT pd.id AS dayId, pd.position AS dayPosition, pd.name AS dayName, "
            + "pe.id AS programExerciseId, pe.position AS exercisePosition, pe.setCount, pe.style, "
            + "pe.lowerBoundOverride, pe.startWeightKg, pe.incrementKg, e.id AS exerciseId, e.name AS exerciseName, e.isBodyweight "
            + "FROM programs p "
            + "JOIN program_days pd ON pd.programId = p.id "
            + "JOIN program_exercises pe ON pe.programDayId = pd.id "
            + "JOIN exercises e ON e.id = pe.exerciseId "
            + "WHERE p.userId = :userId AND p.isActive = 1 "
            + "ORDER BY pd.position, pe.position")
    LiveData<List<ProgramRow>> observeActiveRows(long userId);

    // --- Program günü düzenleme ---

    /** Arka plan thread'inde: aktif programın günleri, sırasıyla */
    @Query("SELECT pd.* FROM program_days pd JOIN programs p ON p.id = pd.programId "
            + "WHERE p.userId = :userId AND p.isActive = 1 ORDER BY pd.position")
    List<ProgramDay> activeDays(long userId);

    /** Tek günün hareketleri, sırasıyla (gün düzenleme ekranı). */
    @Query("SELECT pd.id AS dayId, pd.position AS dayPosition, pd.name AS dayName, "
            + "pe.id AS programExerciseId, pe.position AS exercisePosition, pe.setCount, pe.style, "
            + "pe.lowerBoundOverride, pe.startWeightKg, pe.incrementKg, e.id AS exerciseId, e.name AS exerciseName, e.isBodyweight "
            + "FROM program_days pd "
            + "JOIN program_exercises pe ON pe.programDayId = pd.id "
            + "JOIN exercises e ON e.id = pe.exerciseId "
            + "WHERE pd.id = :dayId "
            + "ORDER BY pe.position")
    LiveData<List<ProgramRow>> observeDayRows(long dayId);

    /** Arka plan thread'inde: günün hareket satırları, sırasıyla */
    @Query("SELECT * FROM program_exercises WHERE programDayId = :dayId ORDER BY position")
    List<ProgramExercise> dayExercises(long dayId);

    /** Arka plan thread'inde; yoksa null */
    @Query("SELECT * FROM program_exercises WHERE id = :id")
    ProgramExercise findExercise(long id);

    @Insert
    long insertExercise(ProgramExercise exercise);

    @Update
    void updateExercises(List<ProgramExercise> exercises);

    @Delete
    void deleteExercise(ProgramExercise exercise);

    /**
     * Aktif programda en son tamamlanan planlı antrenmanın gün sırası (sıra modeli).
     * Hiç antrenman yoksa null. Serbest antrenman (programDayId boş) sayılmaz.
     */
    @Query("SELECT pd.position FROM workouts w "
            + "JOIN program_days pd ON pd.id = w.programDayId "
            + "JOIN programs p ON p.id = pd.programId "
            + "WHERE p.userId = :userId AND p.isActive = 1 AND w.status = 'COMPLETED' "
            + "ORDER BY w.date DESC, w.id DESC LIMIT 1")
    LiveData<Integer> observeLastCompletedDayPosition(long userId);

    /** Arka plan thread'inde (hatırlatıcı): en son tamamlanan program gününün sırası; yoksa null */
    @Query("SELECT pd.position FROM workouts w "
            + "JOIN program_days pd ON pd.id = w.programDayId "
            + "JOIN programs p ON p.id = pd.programId "
            + "WHERE p.userId = :userId AND p.isActive = 1 AND w.status = 'COMPLETED' "
            + "ORDER BY w.date DESC, w.id DESC LIMIT 1")
    Integer lastCompletedDayPosition(long userId);
}
