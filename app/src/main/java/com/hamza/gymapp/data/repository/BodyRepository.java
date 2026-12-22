package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.dao.BodyDao;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.StepDay;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * Kilo/ölçü kayıtları ve günlük adım verisine erişim. Kilo kaydı eklenince, değişince veya
 * silinince profildeki "güncel kilo" en son tarihli kiloya eşitlenir.
 */
public class BodyRepository {

    private static final String TAG = "BodyRepository";

    /** Kaydetme sonucu */
    public enum SaveResult { SAVED, DUPLICATE_DATE, ERROR }

    /** Sonuç arka plan thread'inden gelir */
    public interface Callback<T> {
        void onComplete(T result);
    }

    private final AppDatabase db;
    private final BodyDao dao;
    private final ExecutorService executor;

    public BodyRepository(Context context) {
        db = AppDatabase.getInstance(context);
        dao = db.bodyDao();
        executor = AppDatabase.databaseExecutor;
    }

    public LiveData<List<BodyEntry>> observeEntries(long userId) {
        return dao.observeAll(userId);
    }

    /** Düzenlenecek kaydı yükler; bulunamazsa null */
    public void load(long id, Callback<BodyEntry> callback) {
        executor.execute(() -> callback.onComplete(dao.findById(id)));
    }

    /** Yeni kaydı ekler veya var olanı günceller (id 0 = yeni). Aynı güne ikinci kayıt eklenmez. */
    public void save(BodyEntry entry, Callback<SaveResult> callback) {
        executor.execute(() -> {
            try {
                SaveResult result = db.runInTransaction(() -> {
                    Long existing = dao.findIdByDate(entry.userId, entry.date);
                    if (existing != null && existing != entry.id) return SaveResult.DUPLICATE_DATE;
                    if (entry.id == 0) dao.insert(entry);
                    else dao.update(entry);
                    syncProfileWeight(entry.userId);
                    return SaveResult.SAVED;
                });
                callback.onComplete(result);
            } catch (RuntimeException e) {
                Log.e(TAG, "Kayıt kaydedilemedi", e);
                callback.onComplete(SaveResult.ERROR);
            }
        });
    }

    public void delete(long id, long userId, @Nullable Callback<Boolean> callback) {
        executor.execute(() -> {
            boolean ok;
            try {
                db.runInTransaction(() -> {
                    dao.delete(id);
                    syncProfileWeight(userId);
                });
                ok = true;
            } catch (RuntimeException e) {
                Log.e(TAG, "Kayıt silinemedi", e);
                ok = false;
            }
            if (callback != null) callback.onComplete(ok);
        });
    }

    /** Profildeki kilo, en son tarihli kilo kaydına eşitlenir (kilo kaydı yoksa değişmez) */
    private void syncProfileWeight(long userId) {
        Double latest = dao.latestWeight(userId);
        if (latest != null) dao.updateProfileWeight(userId, latest);
    }

    // --- Adımlar ---

    public LiveData<List<StepDay>> observeSteps(long userId, long fromDate) {
        return dao.observeStepsFrom(userId, fromDate);
    }

    /** Gün → adım farklarını ekler (arka plan thread'inde çağrılır) */
    public void addStepsSync(long userId, Map<Long, Integer> stepsByDay) {
        db.runInTransaction(() -> {
            for (Map.Entry<Long, Integer> e : stepsByDay.entrySet()) {
                dao.ensureStepDay(userId, e.getKey());
                dao.addSteps(userId, e.getKey(), e.getValue());
            }
        });
    }

    // --- Aktivite düzeyi ---

    public LiveData<List<Long>> observeCompletedDates(long userId, long fromDate) {
        return dao.observeCompletedDatesFrom(userId, fromDate);
    }

    public LiveData<Long> observeFirstCompletedDate(long userId) {
        return dao.observeFirstCompletedDate(userId);
    }
}
