package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.Program;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.session.SessionManager;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Program sekmesinin verisi. İki kaynak (program satırları + en son tamamlanan gün)
 * MediatorLiveData ile birleştirilir: biri değişince ekran durumu yeniden hesaplanır.
 */
public class ProgramViewModel extends AndroidViewModel {

    /** Ekranın o anki hâli */
    public static final class State {
        /** Boşsa kullanıcının programı yok */
        public final List<ProgramDays.DayGroup> days;
        /** Sıradaki günün days listesindeki indeksi (sıra modeli); program yoksa -1 */
        public final int nextIndex;

        State(List<ProgramDays.DayGroup> days, int nextIndex) {
            this.days = days;
            this.nextIndex = nextIndex;
        }
    }

    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private final LiveData<Profile> profile;
    private final LiveData<Program> program;
    /** Program hareketlerinin bir sonraki antrenmandaki hedef ağırlıkları */
    private final ProgramTargets targets;

    private List<ProgramRow> rows;
    private boolean rowsLoaded;
    @Nullable
    private Integer lastCompletedPosition;

    public ProgramViewModel(@NonNull Application application) {
        super(application);
        long userId = new SessionManager(application).getUserId();
        ProgramRepository repository = new ProgramRepository(application);
        profile = new ProfileRepository(application).observeProfile(userId);
        program = repository.observeActiveProgram(userId);

        LiveData<List<ProgramRow>> activeRows = repository.observeActiveRows(userId);
        targets = new ProgramTargets(application, userId, activeRows);
        state.addSource(activeRows, newRows -> {
            rows = newRows != null ? newRows : Collections.emptyList();
            rowsLoaded = true;
            recompute();
        });
        state.addSource(repository.observeLastCompletedDayPosition(userId), position -> {
            lastCompletedPosition = position;
            recompute();
        });
    }

    private void recompute() {
        if (!rowsLoaded) return; // satırlar gelmeden "program yok" gösterme
        List<ProgramDays.DayGroup> days = ProgramDays.group(rows);
        state.setValue(new State(days, ProgramDays.nextIndex(days, lastCompletedPosition)));
    }

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<Map<Long, Double>> getTargets() {
        return targets.get();
    }

    public LiveData<Profile> getProfile() {
        return profile;
    }

    /** Aktif program (adı için); yoksa null */
    public LiveData<Program> getProgram() {
        return program;
    }
}
