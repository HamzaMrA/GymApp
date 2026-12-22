package com.hamza.gymapp.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.entity.User;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.repository.UserRepository;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.rest.RestTimerManager;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.nutrition.NutritionSource;
import com.hamza.gymapp.ui.program.ProgramDays;
import com.hamza.gymapp.ui.program.ProgramTargets;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Ana sayfanın verisi: kullanıcı adı, sıradaki antrenman (sıra modeli), devam eden antrenman,
 * günlük beslenme hedefi ve adımlar.
 */
public class HomeViewModel extends AndroidViewModel {

    private final long userId;
    private final WorkoutRepository workoutRepository;
    private final LiveData<User> user;
    private final LiveData<WorkoutListItem> inProgress;
    /** Sıradaki gün; null = programı yok */
    private final MediatorLiveData<NextWorkout> nextWorkout = new MediatorLiveData<>();
    /** Açılacak antrenmanın id'si (tek seferlik); hata olursa -1 */
    private final MutableLiveData<Long> openWorkout = new MutableLiveData<>();
    /** Başlatma sürerken ikinci dokunuş yok sayılır (arka plan thread'i de değiştirir) */
    private volatile boolean starting;

    private List<ProgramRow> rows;
    private boolean rowsLoaded;
    @Nullable
    private Integer lastCompletedPosition;
    private List<ProgramDays.DayGroup> days = Collections.emptyList();
    /** Program hareketlerinin bir sonraki antrenmandaki hedef ağırlıkları */
    private final ProgramTargets targets;
    /** Kalori/makro hedefi ve adımlar */
    private final NutritionSource nutrition;

    /** Ana sayfada gösterilecek sıradaki gün */
    public static final class NextWorkout {
        /** false ise kullanıcının programı yok */
        public final boolean hasProgram;
        @Nullable
        public final ProgramDays.DayGroup day;

        NextWorkout(boolean hasProgram, @Nullable ProgramDays.DayGroup day) {
            this.hasProgram = hasProgram;
            this.day = day;
        }
    }

    public HomeViewModel(@NonNull Application application) {
        super(application);
        userId = new SessionManager(application).getUserId();
        user = new UserRepository(application).observeUser(userId);
        workoutRepository = new WorkoutRepository(application);
        inProgress = workoutRepository.observeInProgress(userId);

        nutrition = new NutritionSource(application, userId);

        ProgramRepository programRepository = new ProgramRepository(application);
        LiveData<List<ProgramRow>> activeRows = programRepository.observeActiveRows(userId);
        targets = new ProgramTargets(application, userId, activeRows);
        nextWorkout.addSource(activeRows, newRows -> {
            rows = newRows != null ? newRows : Collections.emptyList();
            rowsLoaded = true;
            recompute();
        });
        nextWorkout.addSource(programRepository.observeLastCompletedDayPosition(userId), position -> {
            lastCompletedPosition = position;
            recompute();
        });
    }

    private void recompute() {
        if (!rowsLoaded) return;
        days = ProgramDays.group(rows);
        if (days.isEmpty()) {
            nextWorkout.setValue(new NextWorkout(false, null));
            return;
        }
        int next = ProgramDays.nextIndex(days, lastCompletedPosition);
        nextWorkout.setValue(new NextWorkout(true, days.get(next)));
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<NextWorkout> getNextWorkout() {
        return nextWorkout;
    }

    public LiveData<Map<Long, Double>> getTargets() {
        return targets.get();
    }

    public LiveData<NutritionSource.State> getNutrition() {
        return nutrition.get();
    }

    public LiveData<WorkoutListItem> getInProgress() {
        return inProgress;
    }

    /** Aktif programın günleri ("Başka gün" listesi) */
    public List<ProgramDays.DayGroup> getDays() {
        return days;
    }

    public LiveData<Long> getOpenWorkout() {
        return openWorkout;
    }

    public void consumeOpenWorkout() {
        openWorkout.setValue(null);
    }

    /** Bugün için canlı antrenman başlatır; programDayId null ise serbest antrenman. */
    public void start(@Nullable Long programDayId) {
        if (starting) return;
        starting = true;
        workoutRepository.start(userId, programDayId, DateFormats.today(), true, id -> {
            starting = false;
            openWorkout.postValue(id != null ? id : -1L);
        });
    }

    public void delete(long workoutId) {
        workoutRepository.delete(workoutId, ok -> {
            // Silinen antrenmanın dinlenme sayacı ve bildirimi kalmasın
            if (ok != null) RestTimerManager.get(getApplication()).clear(workoutId);
        });
    }
}
