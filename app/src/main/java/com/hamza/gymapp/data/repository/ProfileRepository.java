package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.dao.ProfileDao;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Profile;

import java.util.concurrent.ExecutorService;

/** Profil verisine erişim. */
public class ProfileRepository {

    private static final String TAG = "ProfileRepository";

    /** Kaydetme bitince çağrılır (arka plan thread'inden). */
    public interface SaveCallback {
        void onComplete(boolean success);
    }

    private final ProfileDao profileDao;
    private final ExecutorService executor;

    public ProfileRepository(Context context) {
        profileDao = AppDatabase.getInstance(context).profileDao();
        executor = AppDatabase.databaseExecutor;
    }

    /** Profili ekler veya günceller (arka planda). */
    public void save(Profile profile, SaveCallback callback) {
        executor.execute(() -> {
            try {
                profileDao.upsert(profile);
                callback.onComplete(true);
            } catch (RuntimeException e) {
                Log.e(TAG, "Profil kaydedilemedi", e);
                callback.onComplete(false);
            }
        });
    }

    /** Profili izler; profil yoksa değer null olur. */
    /** Hatırlatıcı ayarlarını kaydeder (arka planda) */
    public void updateReminders(long userId, int mask, int inactivityDays) {
        executor.execute(() -> {
            try {
                profileDao.updateReminders(userId, mask, inactivityDays);
            } catch (RuntimeException e) {
                Log.e(TAG, "Hatırlatıcı ayarı kaydedilemedi", e);
            }
        });
    }

    public LiveData<Profile> observeProfile(long userId) {
        return profileDao.observeByUserId(userId);
    }
}
