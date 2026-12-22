package com.hamza.gymapp.ui.workout;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutExerciseWithSets;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.WorkoutExercise;
import com.hamza.gymapp.data.entity.WorkoutStatus;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.logic.score.SessionScore;
import com.hamza.gymapp.logic.workout.RestTimer;
import com.hamza.gymapp.logic.workout.SetInput;
import com.hamza.gymapp.rest.RestTimerManager;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Antrenman ekranının verisi. Kaynak Room'dur: her onay/ekleme/silme veritabanına yazılır ve
 * liste LiveData ile kendiliğinden güncellenir (uygulama kapansa da kayıt kalır). Ekrana yazılan
 * ama henüz kaydedilmemiş değerler taslak olarak burada tutulur (döndürmede kaybolmaz).
 */
public class WorkoutViewModel extends AndroidViewModel {

    /** Ekranın bir kez işleyeceği sonuç */
    public static final class Event {
        public enum Type { SUMMARY, SAVED, EMPTY_DELETED, DELETED, INVALID, ERROR }

        public final Type type;
        @Nullable
        public final String message;
        /** INVALID: hatalı setin listedeki konumu */
        public final int position;

        Event(Type type, @Nullable String message, int position) {
            this.type = type;
            this.message = message;
            this.position = position;
        }
    }

    private final WorkoutRepository repository;
    /** Dinlenme sayacı (uygulama genelinde tek); sadece canlı antrenmanda kullanılır */
    private final RestTimerManager rest;
    private final UserSettings settings;
    private final MediatorLiveData<List<WorkoutItem>> items = new MediatorLiveData<>();
    private final MutableLiveData<Event> event = new MutableLiveData<>();
    private final Map<Long, String[]> drafts = new HashMap<>();

    private long workoutId = -1;
    private LiveData<WorkoutListItem> workout;
    @Nullable
    private WorkoutListItem currentWorkout;
    @Nullable
    private List<WorkoutExerciseWithSets> currentExercises;
    private final MutableLiveData<Map<Long, WorkoutRepository.ExerciseContext>> loadedContexts =
            new MutableLiveData<>();
    private Map<Long, WorkoutRepository.ExerciseContext> contexts = Collections.emptyMap();
    /** Geçmişi yüklenmiş hareketler; yeni hareket eklenince yeniden yüklenir */
    private Set<Long> contextKeys = Collections.emptySet();
    /** Tamamlanmış antrenmanın seans puanı (açılışta bir kez hesaplanır) */
    private final MutableLiveData<SessionScore.Result> score = new MutableLiveData<>();
    private boolean scoreRequested;
    /** Ekran açıldığındaki setler: kayıt modunda eklenen/silinen set var mı anlamak için */
    @Nullable
    private Set<Long> initialSetIds;
    /** Bitirme/silme sürerken ikinci istek yok sayılır (arka plan thread'i de değiştirir) */
    private volatile boolean busy;

    public WorkoutViewModel(@NonNull Application application) {
        super(application);
        repository = new WorkoutRepository(application);
        rest = RestTimerManager.get(application);
        settings = new UserSettings(application, new SessionManager(application).getUserId());
    }

    public void init(long id) {
        if (workoutId == id) return;
        workoutId = id;
        workout = repository.observeItem(id);
        items.addSource(workout, w -> {
            currentWorkout = w;
            if (w != null && w.status == WorkoutStatus.COMPLETED && !scoreRequested) {
                scoreRequested = true;
                repository.loadScore(id, result -> {
                    if (result != null) score.postValue(result);
                });
            }
            rebuild();
        });
        items.addSource(repository.observeExercises(id), list -> {
            currentExercises = list;
            if (initialSetIds == null) initialSetIds = setIds(list);
            reloadContextsIfNeeded();
            rebuild();
        });
        items.addSource(loadedContexts, map -> {
            contexts = map;
            rebuild();
        });
    }

    public LiveData<WorkoutListItem> getWorkout() {
        return workout;
    }

    public LiveData<List<WorkoutItem>> getItems() {
        return items;
    }

    /** Tamamlanmış antrenmanda seans puanı; canlı ve geriye dönük kayıtta değer gelmez */
    public LiveData<SessionScore.Result> getScore() {
        return score;
    }

    public LiveData<Event> getEvent() {
        return event;
    }

    public void consumeEvent() {
        event.setValue(null);
    }

    private boolean isLive() {
        return currentWorkout != null && currentWorkout.isLive();
    }

    // --- Liste ---

    private void reloadContextsIfNeeded() {
        if (currentExercises == null) return;
        Set<Long> keys = new HashSet<>();
        for (WorkoutExerciseWithSets x : currentExercises) keys.add(x.exercise.id);
        if (keys.equals(contextKeys)) return;
        contextKeys = keys;
        // Sonuç arka plan thread'inden gelir; postValue ana thread'e taşır, liste orada yeniden kurulur
        repository.loadContexts(workoutId, result -> {
            if (result != null) loadedContexts.postValue(result);
        });
    }

    private void rebuild() {
        if (currentWorkout == null || currentExercises == null) return;
        Application app = getApplication();
        boolean live = isLive();
        List<WorkoutItem> list = new ArrayList<>();
        for (WorkoutExerciseWithSets x : currentExercises) {
            WorkoutExercise we = x.exercise;
            String name = x.info != null ? x.info.name : "";
            boolean bodyweight = x.info != null && x.info.isBodyweight;
            WorkoutRepository.ExerciseContext ctx = contexts.get(we.id);

            int upper = we.upperThreshold != null ? we.upperThreshold : 0;
            int lower = we.lowerBound != null ? we.lowerBound : 0;
            String load = WorkoutFormat.load(app, we.targetWeightKg, bodyweight);
            String target = we.plannedSets != null
                    ? app.getString(R.string.workout_target, we.plannedSets, lower, upper, load)
                    : app.getString(R.string.workout_target_free, lower, upper, load);
            list.add(new WorkoutItem.Header(we.id, we.exerciseId, name, target,
                    WorkoutFormat.previous(app, ctx, bodyweight), WorkoutFormat.note(app, ctx)));

            List<ExerciseSet> sets = new ArrayList<>(x.sets);
            sets.sort((a, b) -> Integer.compare(a.position, b.position));
            for (int i = 0; i < sets.size(); i++) {
                ExerciseSet s = sets.get(i);
                boolean weightUnknown = !s.done && s.weightKg == 0 && !bodyweight;
                list.add(new WorkoutItem.SetRow(s.id, name, i + 1, s.weightKg, s.reps, s.done,
                        bodyweight, weightUnknown, live));
            }
            list.add(new WorkoutItem.Footer(we.id, sets.size()));
        }
        items.setValue(list);
    }

    // --- Taslaklar ---

    public void updateDraft(long setId, String weightText, String repsText) {
        drafts.put(setId, new String[]{weightText, repsText});
    }

    @Nullable
    public String[] draft(long setId) {
        return drafts.get(setId);
    }

    // --- Set ve hareket işlemleri ---

    public void setDone(long setId, SetInput input) {
        drafts.remove(setId);
        repository.saveSet(setId, input.weightKg, input.reps, true);
        // Set onayı dinlenme sayacını başlatır
        if (isLive()) startRest(findExercise(setId), setId);
    }

    public void setUndone(long setId, double weightKg, int reps) {
        repository.saveSet(setId, weightKg, reps, false);
    }

    public void addSet(long workoutExerciseId) {
        repository.addSet(workoutExerciseId);
    }

    public void removeLastSet(long workoutExerciseId) {
        repository.removeLastSet(workoutExerciseId);
    }

    /** Canlı kayıtta onaylanmamış set sayısı (bitirirken uyarı için) */
    public int unconfirmedCount() {
        int count = 0;
        List<WorkoutItem> list = items.getValue();
        if (list == null) return 0;
        for (WorkoutItem item : list) {
            if (item instanceof WorkoutItem.SetRow && !((WorkoutItem.SetRow) item).done) count++;
        }
        return count;
    }

    // --- Dinlenme sayacı ---

    public LiveData<RestTimer> getRestTimer() {
        return rest.getState();
    }

    /** Şeritteki "Durdur" (sete girerken) */
    public void stopRest() {
        rest.stop();
    }

    /**
     * Şeritteki "Başlat": sayacı elle başlatır. Hedef, en son onaylanan setin hareketinden; hiç
     * onaylı set yoksa sıradaki setin hareketinden alınır.
     */
    public void startRestManually() {
        if (!isLive() || currentExercises == null) return;
        WorkoutExerciseWithSets latest = null;
        long latestAt = Long.MIN_VALUE;
        for (WorkoutExerciseWithSets x : currentExercises) {
            for (ExerciseSet s : x.sets) {
                if (s.done && s.doneAt != null && s.doneAt > latestAt) {
                    latestAt = s.doneAt;
                    latest = x;
                }
            }
        }
        if (latest == null) latest = firstWithUndoneSet(-1);
        if (latest == null && !currentExercises.isEmpty()) latest = currentExercises.get(0);
        startRest(latest, -1);
    }

    /**
     * Sayacı başlatır. Başlangıç anı şimdi alınır; hareketin hedefi arka planda okunduktan sonra
     * sayaç bu anla kurulur (gecikme süreye eklenmez).
     *
     * @param doneSetId az önce onaylanan set (sıradaki set hesabında yapılmış sayılır); yoksa −1
     */
    private void startRest(@Nullable WorkoutExerciseWithSets exercise, long doneSetId) {
        if (exercise == null) return;
        long startedAt = System.currentTimeMillis();
        String name = exercise.info != null ? exercise.info.name : "";
        String next = nextSetLabel(doneSetId);
        long id = workoutId;
        repository.restTargetSeconds(exercise.exercise, settings.isRestWarningsEnabled(),
                target -> rest.start(id, startedAt, target, name, next));
    }

    @Nullable
    private WorkoutExerciseWithSets findExercise(long setId) {
        if (currentExercises == null) return null;
        for (WorkoutExerciseWithSets x : currentExercises) {
            for (ExerciseSet s : x.sets) {
                if (s.id == setId) return x;
            }
        }
        return null;
    }

    /** Listede yapılmamış seti olan ilk hareket (doneSetId yapılmış sayılır) */
    @Nullable
    private WorkoutExerciseWithSets firstWithUndoneSet(long doneSetId) {
        if (currentExercises == null) return null;
        for (WorkoutExerciseWithSets x : currentExercises) {
            for (ExerciseSet s : x.sets) {
                if (!s.done && s.id != doneSetId) return x;
            }
        }
        return null;
    }

    /** Sıradaki yapılmamış set, ör. "Bench Press, 2. set"; hepsi yapıldıysa null */
    @Nullable
    private String nextSetLabel(long doneSetId) {
        WorkoutExerciseWithSets x = firstWithUndoneSet(doneSetId);
        if (x == null) return null;
        List<ExerciseSet> sets = new ArrayList<>(x.sets);
        sets.sort((a, b) -> Integer.compare(a.position, b.position));
        for (int i = 0; i < sets.size(); i++) {
            ExerciseSet s = sets.get(i);
            if (!s.done && s.id != doneSetId) {
                String name = x.info != null ? x.info.name : "";
                return getApplication().getString(R.string.rest_set_label, name, i + 1);
            }
        }
        return null;
    }

    // --- Kaydedilmemiş değişiklikler (kayıt modu) ---

    /**
     * Kayıt modunda (geçmiş antrenmanı düzenleme / geriye dönük kayıt) kaydedilmemiş değişiklik var
     * mı: ekrana yazılmış değer veya tamamlanmış antrenmanda eklenen/silinen set. Canlı kayıtta her
     * şey anında kaydedildiği için hep false.
     */
    public boolean hasUnsavedChanges() {
        if (currentWorkout == null || isLive()) return false;
        if (!drafts.isEmpty()) return true;
        return currentWorkout.status == WorkoutStatus.COMPLETED && initialSetIds != null
                && currentExercises != null && !initialSetIds.equals(setIds(currentExercises));
    }

    /** Henüz kaydedilmemiş geriye dönük kayıt mı (çıkış penceresinin metni için) */
    public boolean isPastEntry() {
        return currentWorkout != null && currentWorkout.isPastEntry();
    }

    /**
     * Kaydetmeden çık: yazılan değerler atılır; tamamlanmış antrenmanda sonradan eklenen onaysız
     * setler silinir. Geriye dönük kayıt olduğu gibi kalır (Ana sayfadan devam edilir).
     */
    public void discardChanges() {
        drafts.clear();
        if (currentWorkout != null && currentWorkout.status == WorkoutStatus.COMPLETED) {
            repository.discardUnsaved(workoutId);
        }
    }

    private static Set<Long> setIds(List<WorkoutExerciseWithSets> list) {
        Set<Long> ids = new HashSet<>();
        for (WorkoutExerciseWithSets x : list) {
            for (ExerciseSet s : x.sets) ids.add(s.id);
        }
        return ids;
    }

    // --- Bitirme ve silme ---

    /**
     * Antrenmanı bitirir. Canlı kayıtta onaylanan setler kalır. Kayıt modunda (geriye dönük veya
     * düzenleme) ekrandaki tüm değerler doğrulanır ve yazılır; hatalı set varsa bildirilir.
     */
    public void finish() {
        if (busy || currentWorkout == null) return;
        List<WorkoutRepository.SetValue> values = new ArrayList<>();
        if (!isLive()) {
            Event invalid = collectValues(values);
            if (invalid != null) {
                event.setValue(invalid);
                return;
            }
        }
        boolean wasInProgress = currentWorkout.status == WorkoutStatus.IN_PROGRESS;
        busy = true;
        repository.finish(workoutId, values, kept -> {
            busy = false;
            if (kept != null) rest.clear(workoutId);
            if (kept == null) {
                event.postValue(new Event(Event.Type.ERROR, null, -1));
            } else if (!kept) {
                event.postValue(new Event(Event.Type.EMPTY_DELETED, null, -1));
            } else {
                event.postValue(new Event(wasInProgress ? Event.Type.SUMMARY : Event.Type.SAVED, null, -1));
            }
        });
    }

    /** Kayıt modu: her setin değeri (taslak veya kayıtlı); ilk hatalı sette durur. */
    @Nullable
    private Event collectValues(List<WorkoutRepository.SetValue> out) {
        List<WorkoutItem> list = items.getValue();
        if (list == null) return null;
        Application app = getApplication();
        for (int position = 0; position < list.size(); position++) {
            WorkoutItem item = list.get(position);
            if (!(item instanceof WorkoutItem.SetRow)) continue;
            WorkoutItem.SetRow row = (WorkoutItem.SetRow) item;
            String[] draft = drafts.get(row.setId);
            if (draft == null && !row.weightUnknown) {
                // Dokunulmamış satır: kayıtlı değer aynen yazılır (metne çevirip yuvarlamadan)
                out.add(new WorkoutRepository.SetValue(row.setId, row.weightKg, row.reps));
                continue;
            }
            String weightText = draft != null ? draft[0] : "";
            String repsText = draft != null ? draft[1] : String.valueOf(row.reps);
            SetInput input = SetInput.parse(weightText, repsText, row.bodyweight);
            if (!input.isValid()) {
                String reason = input.weightError != Validator.Error.NONE
                        ? FormUtils.messageFor(app, input.weightError, SetInput.minWeight(row.bodyweight),
                        Constants.SET_WEIGHT_MAX_KG)
                        : FormUtils.messageFor(app, input.repsError, Constants.SET_REPS_MIN,
                        Constants.SET_REPS_MAX);
                return new Event(Event.Type.INVALID,
                        app.getString(R.string.workout_invalid_set, row.exerciseName, row.number, reason),
                        position);
            }
            out.add(new WorkoutRepository.SetValue(row.setId, input.weightKg, input.reps));
        }
        return null;
    }

    public void delete() {
        if (busy) return;
        busy = true;
        repository.delete(workoutId, ok -> {
            busy = false;
            if (ok != null) rest.clear(workoutId);
            event.postValue(new Event(ok != null ? Event.Type.DELETED : Event.Type.ERROR, null, -1));
        });
    }
}
