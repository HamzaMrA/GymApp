package com.hamza.gymapp.ui.progress;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.ui.program.ProgramDays;

import java.util.Collections;
import java.util.List;

/** Geçmiş antrenman ekleme: seçilen tarih, aktif programın günleri, devam eden antrenman kontrolü. */
public class PastWorkoutViewModel extends AndroidViewModel {

    private final long userId;
    private final WorkoutRepository workoutRepository;
    private final LiveData<List<ProgramDays.DayGroup>> days;
    private final LiveData<WorkoutListItem> inProgress;
    private final MutableLiveData<Boolean> starting = new MutableLiveData<>(false);
    /** Oluşturulan antrenmanın id'si (tek seferlik); hata olursa -1 */
    private final MutableLiveData<Long> created = new MutableLiveData<>();
    /** Seçilen tarih (gün numarası); seçilmediyse null */
    @Nullable
    private Long selectedDate;

    public PastWorkoutViewModel(@NonNull Application application) {
        super(application);
        userId = new SessionManager(application).getUserId();
        workoutRepository = new WorkoutRepository(application);
        days = Transformations.map(new ProgramRepository(application).observeActiveRows(userId),
                rows -> rows != null ? ProgramDays.group(rows) : Collections.emptyList());
        inProgress = workoutRepository.observeInProgress(userId);
    }

    public LiveData<List<ProgramDays.DayGroup>> getDays() {
        return days;
    }

    public LiveData<WorkoutListItem> getInProgress() {
        return inProgress;
    }

    public LiveData<Boolean> getStarting() {
        return starting;
    }

    public LiveData<Long> getCreated() {
        return created;
    }

    public void consumeCreated() {
        created.setValue(null);
    }

    @Nullable
    public Long getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(long epochDay) {
        selectedDate = epochDay;
    }

    /** Geriye dönük kayıt oluşturur (saatler boş); programDayId null ise serbest antrenman. */
    public void create(@Nullable Long programDayId, long epochDay) {
        if (Boolean.TRUE.equals(starting.getValue())) return;
        starting.setValue(true);
        workoutRepository.start(userId, programDayId, epochDay, false, id -> {
            starting.postValue(false);
            created.postValue(id != null ? id : -1L);
        });
    }
}
