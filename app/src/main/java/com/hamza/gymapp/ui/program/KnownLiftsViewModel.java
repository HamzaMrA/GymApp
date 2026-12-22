package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.logic.program.KnownLift;

import java.util.Map;

/** Bilinen kaldırışlar ekranının durumu: program oluşturma işlemi. */
public class KnownLiftsViewModel extends AndroidViewModel {

    private final ProgramRepository repository;
    private final long userId;

    private final MutableLiveData<Boolean> creating = new MutableLiveData<>(false);
    /** Sonuç (tek seferlik): true başarılı, false hata, null henüz yok */
    private final MutableLiveData<Boolean> created = new MutableLiveData<>();

    public KnownLiftsViewModel(@NonNull Application application) {
        super(application);
        repository = new ProgramRepository(application);
        userId = new SessionManager(application).getUserId();
    }

    public LiveData<Boolean> getCreating() {
        return creating;
    }

    public LiveData<Boolean> getCreated() {
        return created;
    }

    public void consumeCreated() {
        created.setValue(null);
    }

    public void createProgram(int weeklyDays, SplitType split, String programName, Map<String, KnownLift> lifts) {
        if (Boolean.TRUE.equals(creating.getValue())) return;
        creating.setValue(true);
        repository.createProgram(userId, weeklyDays, split, programName, lifts, success -> {
            creating.postValue(false);
            created.postValue(success);
        });
    }
}
