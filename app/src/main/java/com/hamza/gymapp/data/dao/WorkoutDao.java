package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.ProgramExercise;
import com.hamza.gymapp.data.entity.Workout;
import com.hamza.gymapp.data.entity.WorkoutExercise;

import java.util.List;

/** Antrenman kayıtları: antrenman, antrenmandaki hareketler ve setler. */
@Dao
public interface WorkoutDao {

    /** Liste satırı sütunları (WorkoutListItem): gün adı + yapılan hareket/set sayısı + toplam hacim */
    String LIST_SELECT = "SELECT w.id AS id, w.date AS date, w.status AS status, "
            + "w.startedAt AS startedAt, w.finishedAt AS finishedAt, w.programDayId AS programDayId, "
            + "pd.name AS dayName, "
            + "(SELECT COUNT(*) FROM workout_exercises we WHERE we.workoutId = w.id AND EXISTS "
            + "  (SELECT 1 FROM sets s WHERE s.workoutExerciseId = we.id AND s.done = 1)) AS exerciseCount, "
            + "(SELECT COUNT(*) FROM sets s JOIN workout_exercises we ON we.id = s.workoutExerciseId "
            + "  WHERE we.workoutId = w.id AND s.done = 1) AS setCount, "
            + "(SELECT COALESCE(SUM(s.weightKg * s.reps), 0) FROM sets s "
            + "  JOIN workout_exercises we ON we.id = s.workoutExerciseId "
            + "  WHERE we.workoutId = w.id AND s.done = 1) AS volumeKg "
            + "FROM workouts w LEFT JOIN program_days pd ON pd.id = w.programDayId ";

    // --- Listeler ---

    /** Tamamlanan antrenmanlar, en yeni önce */
    @Query(LIST_SELECT + "WHERE w.userId = :userId AND w.status = 'COMPLETED' ORDER BY w.date DESC, w.id DESC")
    LiveData<List<WorkoutListItem>> observeHistory(long userId);

    /** Devam eden (yarım kalmış) antrenman; yoksa null */
    @Query(LIST_SELECT + "WHERE w.userId = :userId AND w.status = 'IN_PROGRESS' ORDER BY w.id DESC LIMIT 1")
    LiveData<WorkoutListItem> observeInProgress(long userId);

    @Query(LIST_SELECT + "WHERE w.id = :workoutId")
    LiveData<WorkoutListItem> observeItem(long workoutId);

    @Query("SELECT id FROM workouts WHERE userId = :userId AND status = 'IN_PROGRESS' ORDER BY id DESC LIMIT 1")
    Long findInProgressId(long userId);

    @Query("SELECT * FROM workouts WHERE id = :workoutId")
    Workout findById(long workoutId);

    // --- Antrenmanın hareketleri ve setleri ---

    /** @Transaction: hareket ve set sorguları aynı anda okunur (tutarlı görüntü) */
    @Transaction
    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY position")
    LiveData<List<WorkoutExerciseWithSets>> observeExercises(long workoutId);

    @Transaction
    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY position")
    List<WorkoutExerciseWithSets> getExercises(long workoutId);

    @Insert
    long insertWorkout(Workout workout);

    @Insert
    long insertExercise(WorkoutExercise exercise);

    @Insert
    void insertSets(List<ExerciseSet> sets);

    @Query("SELECT COALESCE(MAX(position), -1) FROM workout_exercises WHERE workoutId = :workoutId")
    int maxExercisePosition(long workoutId);

    @Query("SELECT * FROM sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY position DESC LIMIT 1")
    ExerciseSet findLastSet(long workoutExerciseId);

    /** Canlı kayıt: set onaylanır veya onayı kaldırılır */
    @Query("UPDATE sets SET weightKg = :weightKg, reps = :reps, done = :done, doneAt = :doneAt WHERE id = :setId")
    void updateSet(long setId, double weightKg, int reps, boolean done, Long doneAt);

    /** Kayıt modu (geriye dönük / düzenleme): değerler yazılır, set tamamlandı sayılır, zamanı korunur */
    @Query("UPDATE sets SET weightKg = :weightKg, reps = :reps, done = 1 WHERE id = :setId")
    void saveSetAsDone(long setId, double weightKg, int reps);

    @Query("DELETE FROM sets WHERE id = :setId")
    void deleteSet(long setId);

    @Query("SELECT COUNT(*) FROM sets WHERE workoutExerciseId = :workoutExerciseId")
    int countSets(long workoutExerciseId);

    @Query("DELETE FROM workout_exercises WHERE id = :workoutExerciseId")
    void deleteExercise(long workoutExerciseId);

    // --- Bitirme ve silme ---

    @Query("DELETE FROM sets WHERE done = 0 AND workoutExerciseId IN "
            + "(SELECT id FROM workout_exercises WHERE workoutId = :workoutId)")
    void deleteUndoneSets(long workoutId);

    /**
     * Seti kalmamış plan dışı hareketleri siler. Planlı hareketin plan kopyası (setleri hiç yapılmasa
     * da) kalır: seans puanında Tamamlama planlanan setlere göre hesaplanır.
     */
    @Query("DELETE FROM workout_exercises WHERE workoutId = :workoutId AND plannedSets IS NULL AND NOT EXISTS "
            + "(SELECT 1 FROM sets s WHERE s.workoutExerciseId = workout_exercises.id)")
    void deleteEmptyUnplannedExercises(long workoutId);

    /** Antrenmandaki onaylı set sayısı (hiç yoksa antrenman boştur) */
    @Query("SELECT COUNT(*) FROM sets s JOIN workout_exercises we ON we.id = s.workoutExerciseId "
            + "WHERE we.workoutId = :workoutId AND s.done = 1")
    int countDoneSets(long workoutId);


    @Query("UPDATE workouts SET status = 'COMPLETED', finishedAt = :finishedAt WHERE id = :workoutId")
    void complete(long workoutId, Long finishedAt);

    /** Başlangıç ve bitiş saatini yazar (örnek veri: geçmiş tarihli kayda saat verilir) */
    @Query("UPDATE workouts SET startedAt = :startedAt, finishedAt = :finishedAt WHERE id = :workoutId")
    void setTimes(long workoutId, Long startedAt, Long finishedAt);

    /** Setin onay zamanını yazar (örnek veri) */
    @Query("UPDATE sets SET doneAt = :doneAt WHERE id = :setId")
    void setDoneAt(long setId, Long doneAt);

    /** Antrenmanı siler; hareketleri ve setleri CASCADE ile silinir */
    @Query("DELETE FROM workouts WHERE id = :workoutId")
    void deleteWorkout(long workoutId);

    // --- Geçmiş (ilerleme kuralı ve "Geçen:" satırı) ---

    /**
     * Bir hareketin tamamlanmış antrenmanlardaki kayıtları, en yeni önce. Sınır: verilen tarihten
     * önceki günler + aynı gün içinde id'si maxIdSameDay'i geçmeyenler (antrenmanın kendisi hariç
     * tutulacaksa maxIdSameDay = antrenman id − 1).
     */
    @Query("SELECT we.*, w.date AS sessionDate FROM workout_exercises we "
            + "JOIN workouts w ON w.id = we.workoutId "
            + "WHERE w.userId = :userId AND we.exerciseId = :exerciseId AND w.status = 'COMPLETED' "
            + "AND (w.date < :date OR (w.date = :date AND w.id <= :maxIdSameDay)) "
            + "AND EXISTS (SELECT 1 FROM sets s WHERE s.workoutExerciseId = we.id AND s.done = 1) "
            + "ORDER BY w.date DESC, w.id DESC, we.position DESC LIMIT :limit")
    List<PreviousSessionRow> previousSessions(long userId, long exerciseId, long date,
                                              long maxIdSameDay, int limit);

    @Query("SELECT * FROM sets WHERE workoutExerciseId = :workoutExerciseId AND done = 1 ORDER BY position")
    List<ExerciseSet> doneSets(long workoutExerciseId);

    /** Kullanıcının bir hareketteki tüm onaylı setleri (tamamlanmış antrenmanlar), rekorlar için */
    @Query("SELECT s.weightKg AS weightKg, s.reps AS reps, w.date AS date, w.id AS workoutId FROM sets s "
            + "JOIN workout_exercises we ON we.id = s.workoutExerciseId "
            + "JOIN workouts w ON w.id = we.workoutId "
            + "WHERE w.userId = :userId AND we.exerciseId = :exerciseId AND w.status = 'COMPLETED' AND s.done = 1 "
            + "ORDER BY w.date, w.id, s.position")
    List<RecordSetRow> recordSets(long userId, long exerciseId);

    // --- Hatırlatıcılar ---

    /** Son tamamlanan antrenmanın günü; hiç yoksa null */
    @Query("SELECT MAX(date) FROM workouts WHERE userId = :userId AND status = 'COMPLETED'")
    Long lastCompletedDate(long userId);

    /** O gün başlatılmış veya bitmiş antrenman sayısı */
    @Query("SELECT COUNT(*) FROM workouts WHERE userId = :userId AND date = :date")
    int countOnDate(long userId, long date);

    // --- Haftalık rapor ---

    /** Kullanıcının tamamlanmış antrenmanlarındaki tüm onaylı setler, tarih sırasında */
    @Query("SELECT s.weightKg AS weightKg, s.reps AS reps, w.date AS date, w.id AS workoutId, "
            + "we.exerciseId AS exerciseId, e.name AS exerciseName, e.isBodyweight AS bodyweight FROM sets s "
            + "JOIN workout_exercises we ON we.id = s.workoutExerciseId "
            + "JOIN workouts w ON w.id = we.workoutId "
            + "JOIN exercises e ON e.id = we.exerciseId "
            + "WHERE w.userId = :userId AND w.status = 'COMPLETED' AND s.done = 1 "
            + "ORDER BY w.date, w.id, we.position, s.position")
    List<ReportSetRow> reportSets(long userId);

    /** Kullanıcının yaptığı hareketlerin kas bağlantıları (kas radarı için) */
    @Query("SELECT DISTINCT em.* FROM exercise_muscles em "
            + "JOIN workout_exercises we ON we.exerciseId = em.exerciseId "
            + "JOIN workouts w ON w.id = we.workoutId "
            + "WHERE w.userId = :userId AND w.status = 'COMPLETED'")
    List<ExerciseMuscle> reportMuscles(long userId);

    // --- Plan ---

    @Query("SELECT pe.*, e.isBodyweight AS isBodyweight FROM program_exercises pe "
            + "JOIN exercises e ON e.id = pe.exerciseId WHERE pe.programDayId = :programDayId "
            + "ORDER BY pe.position")
    List<PlanExerciseRow> planForDay(long programDayId);

}
