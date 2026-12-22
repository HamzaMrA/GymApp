package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Upsert;

import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.entity.Muscle;

import java.util.List;

/** Hareket kütüphanesi ve kas tabloları. */
@Dao
public interface ExerciseDao {

    @Query("SELECT COUNT(*) FROM exercises")
    int count();

    // --- Tohum verisi (assets/seed) ---

    /** Kas yoksa ekler, varsa adını günceller */
    @Upsert
    void upsertMuscles(List<Muscle> muscles);

    /** Eklenen satırın id'sini döndürür */
    @Insert
    long insertExercise(Exercise exercise);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertExerciseMuscles(List<ExerciseMuscle> links);

    @Query("DELETE FROM exercise_muscles WHERE exerciseId = :exerciseId")
    void deleteMuscleLinks(long exerciseId);

    /** Tohum dosyasının sahip olduğu alanlar (wger alanlarına dokunmaz) */
    @Query("UPDATE exercises SET name = :name, category = :category, isBodyweight = :isBodyweight, "
            + "descriptionTr = :descriptionTr WHERE id = :id")
    void updateSeedFields(long id, String name, String category, boolean isBodyweight, String descriptionTr);

    /** wger kimliğinden yerel id; yoksa null */
    @Query("SELECT id FROM exercises WHERE wgerId = :wgerId")
    Long findIdByWgerId(int wgerId);

    // --- wger senkronu ---

    /** Yerelde kayıtlı kas kimlikleri; bilinmeyen kas kimliğine bağ eklenmez (yabancı anahtar) */
    @Query("SELECT id FROM muscles")
    List<Integer> muscleIds();

    /** wger'in sahip olduğu alanlar (görsel, atıf, İngilizce açıklama); ad ve Türkçe açıklama korunur */
    @Query("UPDATE exercises SET descriptionEn = :descriptionEn, imageUrl = :imageUrl, "
            + "thumbnailUrl = :thumbnailUrl, imageAuthor = :imageAuthor, imageLicense = :imageLicense, "
            + "syncedAt = :syncedAt WHERE id = :id")
    void updateWgerFields(long id, String descriptionEn, String imageUrl, String thumbnailUrl,
                          String imageAuthor, String imageLicense, long syncedAt);

    /** Hareketi siler; bir programda veya antrenman kaydında kullanılıyorsa dokunmaz (kas bağları CASCADE). */
    @Query("DELETE FROM exercises WHERE id = :id "
            + "AND NOT EXISTS (SELECT 1 FROM program_exercises WHERE exerciseId = :id) "
            + "AND NOT EXISTS (SELECT 1 FROM workout_exercises WHERE exerciseId = :id)")
    void deleteIfUnused(long id);

    // --- Kütüphane ekranı ---

    /**
     * Ada göre arama + kategori filtresi. LIKE '%kelime%': adın içinde geçenler.
     * Kategori boşsa ("") tüm kategoriler.
     */
    @Query("SELECT id, name, category, thumbnailUrl FROM exercises "
            + "WHERE name LIKE '%' || :query || '%' AND (:category = '' OR category = :category) "
            + "ORDER BY name COLLATE NOCASE")
    LiveData<List<ExerciseListItem>> observeLibrary(String query, String category);

    @Query("SELECT DISTINCT category FROM exercises ORDER BY category")
    LiveData<List<String>> observeCategories();

    @Query("SELECT * FROM exercises WHERE id = :id")
    LiveData<Exercise> observeById(long id);

    /** Arka plan thread'inde; yoksa null */
    @Query("SELECT * FROM exercises WHERE id = :id")
    Exercise findById(long id);

    /** Hareketin kasları (ad + ana mı), önce ana kaslar */
    @Query("SELECT m.name AS name, em.isPrimary AS isPrimary FROM exercise_muscles em "
            + "JOIN muscles m ON m.id = em.muscleId WHERE em.exerciseId = :exerciseId "
            + "ORDER BY em.isPrimary DESC, m.name")
    LiveData<List<MuscleRow>> observeMuscles(long exerciseId);
}
