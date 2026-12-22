package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.data.repository.ProgramRepository;

/**
 * Hareket ayarları ekranının verisi. Form değerleri Kaydet'e kadar ekranda (taslak) kalır;
 * "Değiştir" ile seçilen yeni hareket de kaydedilene kadar burada tutulur.
 */
public class ExerciseSettingsViewModel extends AndroidViewModel {

    private final ProgramRepository repository;
    private long programExerciseId = -1;

    private final MutableLiveData<ProgramRepository.ExerciseSettings> settings = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadFailed = new MutableLiveData<>(false);
    /** "Değiştir" ile seçilen hareket; seçilmediyse null */
    private final MutableLiveData<ProgramRepository.ExerciseChoice> choice = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<ProgramRepository.EditResult> saveResult = new MutableLiveData<>();

    /** Form kayıtlı değerlerle bir kez dolduruldu mu (döndürmede kullanıcının girdisi ezilmesin) */
    private boolean prefilled;
    /** Seçilen hareketin varsayılan artış adımı forma yazıldı mı */
    private boolean choiceApplied = true;
    /** Spinner'da en son seçili stil: kullanıcının stili değiştirdiğini anlamak için */
    @Nullable
    private TrainingStyle selectedStyle;

    public ExerciseSettingsViewModel(@NonNull Application application) {
        super(application);
        repository = new ProgramRepository(application);
    }

    public void init(long id) {
        if (programExerciseId == id) return;
        programExerciseId = id;
        repository.loadSettings(id, result -> {
            if (result == null) loadFailed.postValue(true);
            else settings.postValue(result);
        });
    }

    public LiveData<ProgramRepository.ExerciseSettings> getSettings() {
        return settings;
    }

    public LiveData<Boolean> getLoadFailed() {
        return loadFailed;
    }

    public LiveData<ProgramRepository.ExerciseChoice> getChoice() {
        return choice;
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<ProgramRepository.EditResult> getSaveResult() {
        return saveResult;
    }

    public void consumeSaveResult() {
        saveResult.setValue(null);
    }

    /** İlk çağrıda true döner (form doldurulmalı), sonrakilerde false. */
    public boolean markPrefilled() {
        if (prefilled) return false;
        prefilled = true;
        return true;
    }

    public boolean isPrefilled() {
        return prefilled;
    }

    /** Yeni seçilen hareketin artış adımı forma henüz yazılmadıysa true döner ve yazıldı sayar. */
    public boolean takeChoiceToApply() {
        if (choiceApplied) return false;
        choiceApplied = true;
        return true;
    }

    @Nullable
    public TrainingStyle getSelectedStyle() {
        return selectedStyle;
    }

    public void setSelectedStyle(TrainingStyle style) {
        selectedStyle = style;
    }

    /** "Değiştir" ile seçilen hareketi yükler (kaydedilmez). */
    public void pick(long exerciseId) {
        repository.loadChoice(exerciseId, result -> {
            if (result == null) return;
            choiceApplied = false;
            choice.postValue(result);
        });
    }

    /** Kaydedilecek hareket: değiştirildiyse yenisi, değilse mevcut. */
    public long currentExerciseId() {
        ProgramRepository.ExerciseChoice picked = choice.getValue();
        if (picked != null) return picked.exerciseId;
        ProgramRepository.ExerciseSettings loaded = settings.getValue();
        return loaded != null ? loaded.row.exerciseId : -1;
    }

    public void save(ProgramRepository.SettingsInput input) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        saving.setValue(true);
        repository.saveSettings(programExerciseId, input, result -> {
            saving.postValue(false);
            saveResult.postValue(result);
        });
    }
}
