package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.session.SessionManager;

/** "Program tercihi" ekranının verisi: önerilerde deneyim ve mevcut gün sayısı kullanılır. */
public class ProgramSetupViewModel extends AndroidViewModel {

    private final LiveData<Profile> profile;
    /** Varsayılan seçimler bir kez uygulanır; döndürmede kullanıcının seçimi ezilmesin */
    private boolean defaultsApplied;

    public ProgramSetupViewModel(@NonNull Application application) {
        super(application);
        long userId = new SessionManager(application).getUserId();
        profile = new ProfileRepository(application).observeProfile(userId);
    }

    public LiveData<Profile> getProfile() {
        return profile;
    }

    /** İlk çağrıda true, sonra hep false. */
    public boolean markDefaultsApplied() {
        if (defaultsApplied) return false;
        defaultsApplied = true;
        return true;
    }
}
