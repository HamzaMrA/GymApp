package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.session.SessionManager;

import java.util.List;
import java.util.Map;

/**
 * Gün düzenleme ekranının verisi: günün hareketleri (Room'dan canlı) ve ekle / sil / taşı işlemleri.
 * İşlemler arka planda çalışır; liste veritabanı değişince kendiliğinden güncellenir.
 */
public class DayEditViewModel extends AndroidViewModel {

    private final ProgramRepository repository;
    private final long userId;
    private final MutableLiveData<Long> dayId = new MutableLiveData<>();
    private final LiveData<List<ProgramRow>> rows;
    private final ProgramTargets targets;
    /** Son işlemin sonucu (hata mesajı göstermek için); gösterilince temizlenir */
    private final MutableLiveData<ProgramRepository.EditResult> result = new MutableLiveData<>();

    public DayEditViewModel(@NonNull Application application) {
        super(application);
        repository = new ProgramRepository(application);
        userId = new SessionManager(application).getUserId();
        rows = Transformations.switchMap(dayId, repository::observeDayRows);
        targets = new ProgramTargets(application, userId, rows);
    }

    public void init(long id) {
        Long current = dayId.getValue();
        if (current != null && current == id) return;
        dayId.setValue(id);
    }

    public LiveData<List<ProgramRow>> getRows() {
        return rows;
    }

    /** Hareketlerin bir sonraki antrenmandaki hedef ağırlıkları */
    public LiveData<Map<Long, Double>> getTargets() {
        return targets.get();
    }

    public LiveData<ProgramRepository.EditResult> getResult() {
        return result;
    }

    public void consumeResult() {
        result.setValue(null);
    }

    /** Günde zaten olan hareketler: seçicide tekrar seçilemezler. */
    public long[] dayExerciseIds() {
        List<ProgramRow> list = rows.getValue();
        if (list == null) return new long[0];
        long[] ids = new long[list.size()];
        for (int i = 0; i < list.size(); i++) ids[i] = list.get(i).exerciseId;
        return ids;
    }

    public void add(long exerciseId) {
        Long day = dayId.getValue();
        if (day == null) return;
        repository.addExercise(userId, day, exerciseId, result::postValue);
    }

    public void remove(long programExerciseId) {
        repository.deleteExercise(programExerciseId, result::postValue);
    }

    /** delta: −1 yukarı, +1 aşağı */
    public void move(long programExerciseId, int delta) {
        repository.moveExercise(programExerciseId, delta, result::postValue);
    }
}
