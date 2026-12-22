package com.hamza.gymapp.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.session.SessionManager;

/** Profil formunun durumu (kurulum ve düzenleme aynı ViewModel'i kullanır). */
public class ProfileFormViewModel extends AndroidViewModel {

    private final ProfileRepository repository;
    private final long userId;

    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    /** Kaydetme sonucu (tek seferlik): true başarılı, false hata, null henüz yok */
    private final MutableLiveData<Boolean> saved = new MutableLiveData<>();
    private final MutableLiveData<Boolean> askNewProgram = new MutableLiveData<>(false);

    private LiveData<Profile> existingProfile;
    /** Düzenlemede form bir kez doldurulur; döndürmede kullanıcının değişikliği ezilmesin */
    private boolean prefilled;

    public ProfileFormViewModel(@NonNull Application application) {
        super(application);
        repository = new ProfileRepository(application);
        userId = new SessionManager(application).getUserId();
    }

    public long getUserId() {
        return userId;
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<Boolean> getSaved() {
        return saved;
    }

    public void consumeSaved() {
        saved.setValue(null);
    }

    /** Kayıtlı profil (düzenleme modunda formu doldurmak için). */
    public LiveData<Profile> getExistingProfile() {
        if (existingProfile == null) {
            existingProfile = repository.observeProfile(userId);
        }
        return existingProfile;
    }

    /** İlk çağrıda true döner, sonra hep false: form sadece bir kez doldurulur. */
    public boolean markPrefilled() {
        if (prefilled) return false;
        prefilled = true;
        return true;
    }

    /** true iken ekran "yeni program oluşturulsun mu?" sorusunu gösterir (döndürmede kaybolmaz). */
    public LiveData<Boolean> getAskNewProgram() {
        return askNewProgram;
    }

    public void consumeAskNewProgram() {
        askNewProgram.setValue(false);
    }

    /**
     * Profili kaydeder.
     * @param programAffected deneyim veya odak değiştiyse true: başarılı kayıttan sonra yeni program sorulur
     */
    public void save(Profile profile, boolean programAffected) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        saving.setValue(true);
        repository.save(profile, success -> {
            saving.postValue(false);
            // Soru, sonuçtan önce gönderilir: sonuç işlenirken sorunun bekleyip beklemediği bilinsin
            if (success && programAffected) askNewProgram.postValue(true);
            saved.postValue(success);
        });
    }
}
