package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.api.WgerApi;
import com.hamza.gymapp.data.api.WgerClient;
import com.hamza.gymapp.data.api.WgerExerciseDto;
import com.hamza.gymapp.data.api.WgerMapper;
import com.hamza.gymapp.data.api.WgerPage;
import com.hamza.gymapp.data.dao.ExerciseDao;
import com.hamza.gymapp.data.dao.ExerciseListItem;
import com.hamza.gymapp.data.dao.MuscleRow;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.seed.SeedLoader;
import com.hamza.gymapp.logic.program.ExerciseInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Response;

/**
 * Hareket kütüphanesine erişim. Ekranlar yerel veritabanını okur (çevrimdışı);
 * wger API sadece kütüphaneyi doldurmak/güncellemek için kullanılır (senkron).
 */
public class LibraryRepository {

    private static final String TAG = "LibraryRepository";
    private static final String PREFS_NAME = "library";
    private static final String KEY_LAST_SYNC = "last_sync_at";

    /** Senkronun durumu (ekrandaki ilerleme çubuğu için) */
    public enum SyncStatus { IDLE, RUNNING, DONE, ERROR }

    public static final class SyncState {
        public final SyncStatus status;
        public final int done;
        public final int total;

        SyncState(SyncStatus status, int done, int total) {
            this.status = status;
            this.done = done;
            this.total = total;
        }
    }

    // Senkron durumu static: ekran kapansa da sürer, tüm ekranlar aynı durumu görür
    private static final MutableLiveData<SyncState> SYNC_STATE =
            new MutableLiveData<>(new SyncState(SyncStatus.IDLE, 0, 0));
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

    private final AppDatabase db;
    private final ExerciseDao dao;
    private final SeedLoader seedLoader;
    private final SharedPreferences prefs;
    private final ExecutorService executor;

    public LibraryRepository(Context context) {
        db = AppDatabase.getInstance(context);
        dao = db.exerciseDao();
        seedLoader = new SeedLoader(context);
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        executor = AppDatabase.databaseExecutor;
    }

    public LiveData<List<ExerciseListItem>> observeLibrary(String query, String category) {
        return dao.observeLibrary(query, category);
    }

    public LiveData<List<String>> observeCategories() {
        return dao.observeCategories();
    }

    public LiveData<Exercise> observeExercise(long id) {
        return dao.observeById(id);
    }

    public LiveData<List<MuscleRow>> observeMuscles(long exerciseId) {
        return dao.observeMuscles(exerciseId);
    }

    public LiveData<SyncState> getSyncState() {
        return SYNC_STATE;
    }

    /** Daha önce wger'den tam liste indirildi mi? */
    public boolean hasSynced() {
        return prefs.getLong(KEY_LAST_SYNC, 0) > 0;
    }

    /** Gömülü temel hareketleri (gerekirse) veritabanına yazar; internet gerekmez. */
    public void prepare() {
        executor.execute(() -> {
            try {
                seedLoader.syncSeed(db);
            } catch (RuntimeException e) {
                Log.e(TAG, "Tohum verisi yazılamadı", e);
            }
        });
    }

    /**
     * wger'den tüm hareketleri sayfa sayfa indirir ve veritabanına yazar.
     * Zaten çalışıyorsa ikinci kez başlamaz. Ana thread'den çağrılmalı.
     */
    public void sync() {
        if (!RUNNING.compareAndSet(false, true)) return;
        SYNC_STATE.setValue(new SyncState(SyncStatus.RUNNING, 0, 0));
        executor.execute(() -> {
            int done = 0;
            int total = 0;
            try {
                seedLoader.syncSeed(db); // kaslar önce yazılmalı (yabancı anahtar)
                Set<Integer> knownMuscles = new HashSet<>(dao.muscleIds());
                Map<String, Integer> seedIdsByName = new HashMap<>();
                for (ExerciseInfo info : seedLoader.readExercises().values()) {
                    seedIdsByName.put(WgerMapper.nameKey(info.name), info.wgerId);
                }
                WgerApi api = WgerClient.api();
                int offset = 0;
                boolean hasMore = true;
                while (hasMore) {
                    // Senkron istek; bu arka plan thread'inde cevabı bekler
                    Response<WgerPage<WgerExerciseDto>> response =
                            api.getExercises(WgerApi.PAGE_SIZE, offset).execute();
                    WgerPage<WgerExerciseDto> page = response.body();
                    if (!response.isSuccessful() || page == null || page.results == null) {
                        throw new IOException("wger HTTP " + response.code());
                    }
                    List<WgerMapper.LibraryExercise> mapped = new ArrayList<>();
                    for (WgerExerciseDto dto : page.results) {
                        WgerMapper.LibraryExercise e = WgerMapper.map(dto);
                        if (e != null) mapped.add(e);
                    }
                    long now = System.currentTimeMillis();
                    db.runInTransaction(() -> {
                        for (WgerMapper.LibraryExercise e : mapped) save(e, knownMuscles, seedIdsByName, now);
                    });

                    total = page.count;
                    done += page.results.size();
                    offset += WgerApi.PAGE_SIZE;
                    hasMore = page.next != null;
                    SYNC_STATE.postValue(new SyncState(SyncStatus.RUNNING, done, total));
                }
                prefs.edit().putLong(KEY_LAST_SYNC, System.currentTimeMillis()).apply();
                SYNC_STATE.postValue(new SyncState(SyncStatus.DONE, done, total));
            } catch (IOException | RuntimeException e) {
                // İnternet yok, sunucu hatası vb.: o ana kadar inenler veritabanında kalır
                Log.w(TAG, "wger senkronu başarısız", e);
                SYNC_STATE.postValue(new SyncState(SyncStatus.ERROR, done, total));
            } finally {
                RUNNING.set(false);
            }
        });
    }

    /**
     * Hareket yoksa ekler; varsa sadece wger'in alanlarını günceller.
     * Gömülü hareketlerin adı, Türkçe açıklaması ve kas eşlemesi korunur.
     * Gömülü bir hareketle aynı adı taşıyan wger kopyası eklenmez; önceden eklenmişse
     * (hiçbir programda/kayıtta kullanılmıyorsa) silinir.
     */
    private void save(WgerMapper.LibraryExercise e, Set<Integer> knownMuscles,
                      Map<String, Integer> seedIdsByName, long now) {
        Long id = dao.findIdByWgerId(e.wgerId);
        if (WgerMapper.duplicatesSeed(e, seedIdsByName)) {
            if (id != null) dao.deleteIfUnused(id);
            return;
        }
        if (id != null) {
            dao.updateWgerFields(id, e.descriptionEn, e.imageUrl, e.thumbnailUrl,
                    e.imageAuthor, e.imageLicense, now);
            return;
        }
        Exercise exercise = new Exercise();
        exercise.wgerId = e.wgerId;
        exercise.name = e.name;
        exercise.category = e.category;
        exercise.isBodyweight = e.bodyweight;
        exercise.descriptionEn = e.descriptionEn;
        exercise.imageUrl = e.imageUrl;
        exercise.thumbnailUrl = e.thumbnailUrl;
        exercise.imageAuthor = e.imageAuthor;
        exercise.imageLicense = e.imageLicense;
        exercise.syncedAt = now;
        long newId = dao.insertExercise(exercise);

        List<ExerciseMuscle> links = new ArrayList<>();
        addLinks(links, newId, e.primaryMuscles, true, knownMuscles);
        addLinks(links, newId, e.secondaryMuscles, false, knownMuscles);
        dao.insertExerciseMuscles(links);
    }

    private static void addLinks(List<ExerciseMuscle> links, long exerciseId, int[] muscleIds,
                                 boolean primary, Set<Integer> knownMuscles) {
        for (int muscleId : muscleIds) {
            if (!knownMuscles.contains(muscleId)) continue;
            ExerciseMuscle link = new ExerciseMuscle();
            link.exerciseId = exerciseId;
            link.muscleId = muscleId;
            link.isPrimary = primary;
            links.add(link);
        }
    }
}
