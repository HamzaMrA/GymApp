package com.hamza.gymapp.ui.nutrition;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.repository.BodyRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.ui.DateFormats;

/**
 * Kilo/ölçü formu: yeni kayıtta tarih bugündür; düzenlemede kayıt bir kez yüklenir.
 * Seçilen tarih ve yüklenme durumu ekran döndürülünce korunur (ViewModel yaşamaya devam eder).
 */
public class BodyEntryViewModel extends AndroidViewModel {

    private final long userId;
    private final BodyRepository repository;
    private final MutableLiveData<BodyEntry> loaded = new MutableLiveData<>();
    private final MutableLiveData<BodyRepository.SaveResult> saveResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>();

    private long entryId = -1;
    private long selectedDate = DateFormats.today();
    /** Form alanları yüklenen kayıtla bir kez dolduruldu mu (döndürmede yazılanlar ezilmesin) */
    private boolean formFilled;

    public BodyEntryViewModel(@NonNull Application application) {
        super(application);
        userId = new SessionManager(application).getUserId();
        repository = new BodyRepository(application);
    }

    /** id 0 = yeni kayıt; aynı id ile tekrar çağrılırsa bir şey yapmaz */
    public void init(long id) {
        if (entryId == id) return;
        entryId = id;
        if (id > 0) {
            repository.load(id, entry -> {
                if (entry != null) selectedDate = entry.date;
                loaded.postValue(entry);
            });
        }
    }

    public boolean isEditing() {
        return entryId > 0;
    }

    public LiveData<BodyEntry> getLoaded() {
        return loaded;
    }

    public boolean isFormFilled() {
        return formFilled;
    }

    public void markFormFilled() {
        formFilled = true;
    }

    public long getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(long epochDay) {
        selectedDate = epochDay;
    }

    public LiveData<BodyRepository.SaveResult> getSaveResult() {
        return saveResult;
    }

    public void consumeSaveResult() {
        saveResult.setValue(null);
    }

    public LiveData<Boolean> getDeleted() {
        return deleted;
    }

    public void save(@Nullable Double weight, @Nullable Double waist, @Nullable Double chest, @Nullable Double arm) {
        BodyEntry entry = new BodyEntry();
        entry.id = isEditing() ? entryId : 0;
        entry.userId = userId;
        entry.date = selectedDate;
        entry.weightKg = weight;
        entry.waistCm = waist;
        entry.chestCm = chest;
        entry.armCm = arm;
        repository.save(entry, saveResult::postValue);
    }

    public void delete() {
        if (!isEditing()) return;
        repository.delete(entryId, userId, deleted::postValue);
    }
}
