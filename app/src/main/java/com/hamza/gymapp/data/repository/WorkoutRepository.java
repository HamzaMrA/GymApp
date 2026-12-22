package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.dao.PlanExerciseRow;
import com.hamza.gymapp.data.dao.PreviousSessionRow;
import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.dao.RecordSetRow;
import com.hamza.gymapp.data.dao.WorkoutDao;
import com.hamza.gymapp.data.dao.WorkoutExerciseWithSets;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.ProgramExercise;
import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.data.entity.Workout;
import com.hamza.gymapp.data.entity.WorkoutExercise;
import com.hamza.gymapp.data.entity.WorkoutStatus;
import com.hamza.gymapp.data.seed.SeedLoader;
import com.hamza.gymapp.logic.program.ExerciseInfo;
import com.hamza.gymapp.logic.program.ProgramGenerator;
import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.records.WeeklyProgress;
import com.hamza.gymapp.logic.score.SessionScore;
import com.hamza.gymapp.logic.workout.Progression;
import com.hamza.gymapp.logic.workout.RestTimer;
import com.hamza.gymapp.logic.workout.SessionRecord;
import com.hamza.gymapp.logic.workout.SetPrefill;
import com.hamza.gymapp.logic.workout.SetRecord;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * Antrenman kayıtlarına erişim: başlatma (plan kopyası + hedef ağırlık + hazır setler),
 * set kaydı, hareket ekleme, bitirme, silme ve geçmişe dayalı hesaplar.
 * Her set onayı anında veritabanına yazılır: uygulama kapansa da antrenman kaybolmaz.
 */
public class WorkoutRepository {

    private static final String TAG = "WorkoutRepository";

    /** İlerleme kuralı için okunan geçmiş seans sayısı (düşüş kuralı son ikiye bakar) */
    private static final int HISTORY_LIMIT = 2;

    /** İşlem bitince arka plan thread'inden çağrılır; hata olursa sonuç null. */
    public interface Callback<T> {
        void onComplete(@Nullable T result);
    }

    /** Bir hareketin bu antrenmana göre geçmişi: son seans + ilerleme kuralının sonucu */
    public static final class ExerciseContext {
        /** Aynı hareketin bu antrenmandan önceki son kaydı; yoksa null */
        @Nullable
        public final SessionRecord previous;
        /** Son kaydın tarihi (gün numarası); yoksa null */
        @Nullable
        public final Long previousDate;
        public final Progression.Result progression;

        ExerciseContext(@Nullable SessionRecord previous, @Nullable Long previousDate,
                        Progression.Result progression) {
            this.previous = previous;
            this.previousDate = previousDate;
            this.progression = progression;
        }
    }

    /** Kayıt modunda (geriye dönük / düzenleme) ekrandaki bir setin değerleri */
    public static final class SetValue {
        final long setId;
        final double weightKg;
        final int reps;

        public SetValue(long setId, double weightKg, int reps) {
            this.setId = setId;
            this.weightKg = weightKg;
            this.reps = reps;
        }
    }

    /** Bir hareketin ilerleme kuralı girdileri */
    private static final class Rule {
        boolean bodyweight;
        Double startWeightKg;
        double incrementKg;
    }

    private final AppDatabase db;
    private final WorkoutDao dao;
    private final SeedLoader seedLoader;
    private final ExecutorService executor;

    public WorkoutRepository(Context context) {
        db = AppDatabase.getInstance(context);
        dao = db.workoutDao();
        seedLoader = new SeedLoader(context);
        executor = AppDatabase.databaseExecutor;
    }

    // --- İzleme ---

    public LiveData<List<WorkoutListItem>> observeHistory(long userId) {
        return dao.observeHistory(userId);
    }

    public LiveData<WorkoutListItem> observeInProgress(long userId) {
        return dao.observeInProgress(userId);
    }

    public LiveData<WorkoutListItem> observeItem(long workoutId) {
        return dao.observeItem(workoutId);
    }

    public LiveData<List<WorkoutExerciseWithSets>> observeExercises(long workoutId) {
        return dao.observeExercises(workoutId);
    }

    // --- Başlatma ---

    /**
     * Antrenman başlatır. Program günü verilirse günün hareketleri plan kopyasıyla eklenir
     * (set sayısı, hedef ağırlık, üst eşik, alt sınır) ve setler hazır değerlerle açılır.
     * Zaten devam eden bir antrenman varsa yenisi açılmaz, onun id'si döner.
     *
     * @param programDayId program günü; serbest antrenmanda null (sırayı ilerletmez)
     * @param epochDay     antrenman tarihi (gün numarası)
     * @param live         true: şu an yapılıyor (saatler tutulur); false: geriye dönük kayıt
     */
    public void start(long userId, @Nullable Long programDayId, long epochDay, boolean live,
                      Callback<Long> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(startSync(userId, programDayId, epochDay, live));
            } catch (RuntimeException e) {
                Log.e(TAG, "Antrenman başlatılamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** start'ın aynı thread'de çalışan hâli (arka plan thread'inden çağrılır; demo verisi de kullanır). */
    long startSync(long userId, @Nullable Long programDayId, long epochDay, boolean live) {
        return db.runInTransaction(() -> {
            Long existing = dao.findInProgressId(userId);
            if (existing != null) return existing;
            Workout workout = new Workout();
            workout.userId = userId;
            workout.programDayId = programDayId;
            workout.date = epochDay;
            workout.status = WorkoutStatus.IN_PROGRESS;
            workout.startedAt = live ? System.currentTimeMillis() : null;
            long workoutId = dao.insertWorkout(workout);
            if (programDayId != null) addPlanExercises(userId, workoutId, epochDay, programDayId);
            return workoutId;
        });
    }

    private void addPlanExercises(long userId, long workoutId, long epochDay, long programDayId) {
        int position = 0;
        for (PlanExerciseRow row : dao.planForDay(programDayId)) {
            ProgramExercise plan = row.plan;
            List<PreviousSessionRow> rows = dao.previousSessions(userId, plan.exerciseId, epochDay,
                    workoutId - 1, HISTORY_LIMIT);
            List<SessionRecord> history = toRecords(rows);
            Progression.Result result = Progression.target(history, row.isBodyweight,
                    plan.startWeightKg, plan.incrementKg);
            insertExercise(workoutId, plan.exerciseId, plan.id, position++, plan.setCount,
                    plan.setCount, result.targetWeightKg, plan.style.upperThreshold,
                    plan.style.lowerBound(plan.lowerBoundOverride), history);
        }
    }

    /**
     * Program satırlarının bugün başlatılacak bir antrenmandaki hedef ağırlıkları (antrenman
     * başlatmayla aynı kural: geçmiş kayıtlar, yoksa başlangıç ağırlığı). Değeri null olan satır
     * kalibrasyondur (ağırlığı kullanıcı ilk antrenmanda girer).
     *
     * @return program hareketi id → hedef ağırlık; hata olursa null
     */
    public void nextTargets(long userId, List<ProgramRow> rows, Callback<Map<Long, Double>> callback) {
        executor.execute(() -> {
            try {
                long today = LocalDate.now().toEpochDay();
                // Aynı hareket birden çok günde olabilir: geçmişi bir kez okunur
                Map<Long, List<SessionRecord>> historyByExercise = new HashMap<>();
                Map<Long, Double> targets = new HashMap<>();
                for (ProgramRow row : rows) {
                    List<SessionRecord> history = historyByExercise.get(row.exerciseId);
                    if (history == null) {
                        history = toRecords(dao.previousSessions(userId, row.exerciseId, today,
                                Long.MAX_VALUE, HISTORY_LIMIT));
                        historyByExercise.put(row.exerciseId, history);
                    }
                    Progression.Result result = Progression.target(history, row.isBodyweight,
                            row.startWeightKg, row.incrementKg);
                    targets.put(row.programExerciseId, result.targetWeightKg);
                }
                callback.onComplete(targets);
            } catch (RuntimeException e) {
                Log.e(TAG, "Hedef ağırlıklar hesaplanamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /**
     * Antrenmandaki bir hareketin dinlenme hedefi (sn). Programdaki hareketse programdaki ayar
     * (stil varsayılanı / özel / yok); plan dışı harekette veya program hareketi silindiyse
     * üst eşikten bulunan stilin varsayılanı.
     *
     * @param warningsEnabled kullanıcı hedef uyarılarını kapattıysa false (sonuç null)
     * @return hedef saniye; hedef yoksa null
     */
    public void restTargetSeconds(WorkoutExercise exercise, boolean warningsEnabled, Callback<Integer> callback) {
        executor.execute(() -> {
            Integer target = null;
            try {
                ProgramExercise plan = exercise.programExerciseId != null
                        ? db.programDao().findExercise(exercise.programExerciseId) : null;
                if (plan != null) {
                    target = RestTimer.targetSeconds(plan.restSecondsOverride, plan.style, warningsEnabled);
                } else {
                    TrainingStyle style = TrainingStyle.fromUpperThreshold(
                            exercise.upperThreshold != null ? exercise.upperThreshold : 0);
                    target = RestTimer.targetSeconds(null, style, warningsEnabled);
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "Dinlenme hedefi okunamadı", e);
            }
            callback.onComplete(target);
        });
    }

    /** Plan dışı hareket ekler (serbest antrenman veya plana ek). */
    public void addExercise(long workoutId, long exerciseId, Callback<Boolean> callback) {
        executor.execute(() -> {
            try {
                addExerciseSync(workoutId, exerciseId);
                callback.onComplete(true);
            } catch (RuntimeException e) {
                Log.e(TAG, "Hareket eklenemedi", e);
                callback.onComplete(null);
            }
        });
    }

    /** addExercise'ın aynı thread'de çalışan hâli. */
    void addExerciseSync(long workoutId, long exerciseId) {
        db.runInTransaction(() -> {
            Workout workout = dao.findById(workoutId);
            Exercise exercise = db.exerciseDao().findById(exerciseId);
            if (workout == null || exercise == null) throw new IllegalStateException("Kayıt yok");
            TrainingStyle style = freeStyle(workout.userId, exercise);
            List<SessionRecord> history = toRecords(dao.previousSessions(workout.userId,
                    exerciseId, workout.date, workoutId - 1, HISTORY_LIMIT));
            Rule rule = ruleFor(exercise, null);
            Progression.Result result = Progression.target(history, rule.bodyweight,
                    rule.startWeightKg, rule.incrementKg);
            SessionRecord last = history.isEmpty() ? null : history.get(0);
            insertExercise(workoutId, exerciseId, null, dao.maxExercisePosition(workoutId) + 1,
                    SetPrefill.freeSetCount(last), null, result.targetWeightKg,
                    style.upperThreshold, style.defaultLowerBound(), history);
        });
    }

    /** Hareketi plan kopyasıyla ekler ve setlerini hazır değerlerle açar. */
    private void insertExercise(long workoutId, long exerciseId, @Nullable Long programExerciseId,
                                int position, int setCount, @Nullable Integer plannedSets,
                                @Nullable Double targetWeightKg, int upper, int lower,
                                List<SessionRecord> history) {
        WorkoutExercise we = new WorkoutExercise();
        we.workoutId = workoutId;
        we.exerciseId = exerciseId;
        we.programExerciseId = programExerciseId;
        we.position = position;
        we.plannedSets = plannedSets;
        we.targetWeightKg = targetWeightKg;
        we.upperThreshold = upper;
        we.lowerBound = lower;
        long weId = dao.insertExercise(we);

        SessionRecord last = history.isEmpty() ? null : history.get(0);
        List<SetRecord> prefilled = SetPrefill.prefill(setCount, targetWeightKg, upper, last);
        List<ExerciseSet> sets = new ArrayList<>();
        for (int i = 0; i < prefilled.size(); i++) {
            sets.add(newSet(weId, i, prefilled.get(i).weightKg, prefilled.get(i).reps));
        }
        dao.insertSets(sets);
    }

    private static ExerciseSet newSet(long workoutExerciseId, int position, double weightKg, int reps) {
        ExerciseSet set = new ExerciseSet();
        set.workoutExerciseId = workoutExerciseId;
        set.position = position;
        set.weightKg = weightKg;
        set.reps = reps;
        set.done = false;
        return set;
    }

    // --- Set işlemleri ---

    /** Canlı kayıt: seti onaylar (done) veya onayını kaldırır; değerler yazılır. */
    public void saveSet(long setId, double weightKg, int reps, boolean done) {
        executor.execute(() -> {
            try {
                dao.updateSet(setId, weightKg, reps, done, done ? System.currentTimeMillis() : null);
            } catch (RuntimeException e) {
                Log.e(TAG, "Set kaydedilemedi", e);
            }
        });
    }

    /** Harekete bir set ekler: son setin değerleriyle, onaysız. */
    public void addSet(long workoutExerciseId) {
        executor.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    ExerciseSet last = dao.findLastSet(workoutExerciseId);
                    ExerciseSet set = last != null
                            ? newSet(workoutExerciseId, last.position + 1, last.weightKg, last.reps)
                            : newSet(workoutExerciseId, 0, 0, TrainingStyle.VOLUME.upperThreshold);
                    List<ExerciseSet> one = new ArrayList<>();
                    one.add(set);
                    dao.insertSets(one);
                });
            } catch (RuntimeException e) {
                Log.e(TAG, "Set eklenemedi", e);
            }
        });
    }

    /** Hareketin son setini siler; set kalmazsa hareket de antrenmandan çıkarılır. */
    public void removeLastSet(long workoutExerciseId) {
        executor.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    ExerciseSet last = dao.findLastSet(workoutExerciseId);
                    if (last != null) dao.deleteSet(last.id);
                    if (dao.countSets(workoutExerciseId) == 0) dao.deleteExercise(workoutExerciseId);
                });
            } catch (RuntimeException e) {
                Log.e(TAG, "Set silinemedi", e);
            }
        });
    }

    // --- Bitirme ve silme ---

    /**
     * Antrenmanı bitirir. Kayıt modunda (values dolu) ekrandaki değerler yazılır ve tüm setler
     * tamamlanmış sayılır; canlı kayıtta onaylanmamış setler silinir. Hiç yapılmayan planlı hareket
     * plan kopyasıyla kalır (seans puanı), setsiz plan dışı hareket silinir. Hiç onaylı set kalmazsa
     * antrenman silinir.
     *
     * @return true: kaydedildi; false: boş olduğu için silindi; null: hata
     */
    public void finish(long workoutId, List<SetValue> values, Callback<Boolean> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(finishSync(workoutId, values));
            } catch (RuntimeException e) {
                Log.e(TAG, "Antrenman bitirilemedi", e);
                callback.onComplete(null);
            }
        });
    }

    /** finish'in aynı thread'de çalışan hâli: true kaydedildi, false boş olduğu için silindi. */
    boolean finishSync(long workoutId, List<SetValue> values) {
        return db.runInTransaction(() -> {
            for (SetValue v : values) dao.saveSetAsDone(v.setId, v.weightKg, v.reps);
            dao.deleteUndoneSets(workoutId);
            dao.deleteEmptyUnplannedExercises(workoutId);
            if (dao.countDoneSets(workoutId) == 0) {
                dao.deleteWorkout(workoutId);
                return false;
            }
            Workout workout = dao.findById(workoutId);
            Long finishedAt;
            if (workout.status == WorkoutStatus.COMPLETED) {
                finishedAt = workout.finishedAt; // düzenleme: bitiş zamanı değişmez
            } else {
                finishedAt = workout.startedAt != null ? System.currentTimeMillis() : null;
            }
            dao.complete(workoutId, finishedAt);
            return true;
        });
    }

    /** Antrenmanı (hareketleri ve setleriyle) siler. */
    public void delete(long workoutId, Callback<Boolean> callback) {
        executor.execute(() -> {
            try {
                dao.deleteWorkout(workoutId);
                callback.onComplete(true);
            } catch (RuntimeException e) {
                Log.e(TAG, "Antrenman silinemedi", e);
                callback.onComplete(null);
            }
        });
    }

    /**
     * Kayıt modunda kaydetmeden çıkış: tamamlanmış antrenmana sonradan eklenen onaysız setler ve
     * setsiz kalan plan dışı hareketler silinir; hiç onaylı set kalmadıysa antrenman da silinir
     * (Bitir ile aynı kural).
     */
    public void discardUnsaved(long workoutId) {
        executor.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    dao.deleteUndoneSets(workoutId);
                    dao.deleteEmptyUnplannedExercises(workoutId);
                    if (dao.countDoneSets(workoutId) == 0) dao.deleteWorkout(workoutId);
                });
            } catch (RuntimeException e) {
                Log.e(TAG, "Kaydedilmemiş değişiklikler geri alınamadı", e);
            }
        });
    }

    // --- Geçmişe dayalı hesaplar ---

    /** Antrenmandaki bir hareketin yeni rekorları (özet ekranı) */
    public static final class ExerciseRecords {
        public final String exerciseName;
        public final boolean bodyweight;
        public final List<Records.NewRecord> records;

        ExerciseRecords(String exerciseName, boolean bodyweight, List<Records.NewRecord> records) {
            this.exerciseName = exerciseName;
            this.bodyweight = bodyweight;
            this.records = records;
        }
    }

    /**
     * Bu antrenmanda kırılan rekorlar: her hareketin setleri, aynı hareketin bu antrenmandan önceki
     * (tarih, sonra kayıt sırası) setleriyle kıyaslanır. Hata olursa null.
     */
    public void loadNewRecords(long workoutId, Callback<List<ExerciseRecords>> callback) {
        executor.execute(() -> {
            try {
                Workout workout = dao.findById(workoutId);
                List<ExerciseRecords> result = new ArrayList<>();
                if (workout != null) {
                    for (WorkoutExerciseWithSets x : dao.getExercises(workoutId)) {
                        if (x.info == null) continue;
                        List<Records.Entry> before = new ArrayList<>();
                        List<Records.Entry> current = new ArrayList<>();
                        for (RecordSetRow row : dao.recordSets(workout.userId, x.exercise.exerciseId)) {
                            Records.Entry entry = new Records.Entry(row.weightKg, row.reps, row.date, row.workoutId);
                            if (row.workoutId == workoutId) current.add(entry);
                            else if (row.date < workout.date || (row.date == workout.date && row.workoutId < workoutId)) {
                                before.add(entry);
                            }
                        }
                        List<Records.NewRecord> records = Records.newRecords(before, current, x.info.isBodyweight);
                        if (!records.isEmpty()) {
                            result.add(new ExerciseRecords(x.info.name, x.info.isBodyweight, records));
                        }
                    }
                }
                callback.onComplete(result);
            } catch (RuntimeException e) {
                Log.e(TAG, "Rekorlar hesaplanamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** Hareket detayının istatistikleri: rekorlar ve haftalık gelişim */
    public static final class ExerciseStats {
        public final boolean bodyweight;
        public final Records.Best best;
        /** Haftalık en iyi değerler, en eski hafta başta; kayıtsız hafta null */
        public final Double[] weekly;
        /** İlk haftanın Pazartesi'si */
        public final LocalDate firstWeek;

        ExerciseStats(boolean bodyweight, Records.Best best, Double[] weekly, LocalDate firstWeek) {
            this.bodyweight = bodyweight;
            this.best = best;
            this.weekly = weekly;
            this.firstWeek = firstWeek;
        }
    }

    /** Kullanıcının bir hareketteki rekorları ve son haftalardaki gelişimi; hata olursa null. */
    public void loadExerciseStats(long userId, long exerciseId, boolean bodyweight,
                                  Callback<ExerciseStats> callback) {
        executor.execute(() -> {
            try {
                List<Records.Entry> entries = new ArrayList<>();
                for (RecordSetRow row : dao.recordSets(userId, exerciseId)) {
                    entries.add(new Records.Entry(row.weightKg, row.reps, row.date, row.workoutId));
                }
                LocalDate today = LocalDate.now();
                int weeks = Constants.PROGRESS_WEEKS;
                callback.onComplete(new ExerciseStats(bodyweight, Records.best(entries, bodyweight),
                        WeeklyProgress.weeklyBest(entries, bodyweight, today, weeks),
                        WeeklyProgress.firstWeek(today, weeks)));
            } catch (RuntimeException e) {
                Log.e(TAG, "Hareket istatistikleri okunamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** Antrenmanın seans puanı (kayıtlardan hesaplanır, saklanmaz); hata olursa null. */
    public void loadScore(long workoutId, Callback<SessionScore.Result> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(score(workoutId));
            } catch (RuntimeException e) {
                Log.e(TAG, "Seans puanı hesaplanamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** Birden çok antrenmanın puanı (geçmiş listesi); anahtar antrenman id'si. Hata olursa null. */
    public void loadScores(List<Long> workoutIds, Callback<Map<Long, SessionScore.Result>> callback) {
        executor.execute(() -> {
            try {
                Map<Long, SessionScore.Result> scores = new HashMap<>();
                for (long id : workoutIds) scores.put(id, score(id));
                callback.onComplete(scores);
            } catch (RuntimeException e) {
                Log.e(TAG, "Seans puanları hesaplanamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /**
     * Puanın girdileri: her hareketin plan kopyası, onaylı setleri ve bu antrenmandan önceki son
     * seansı; ağırlık ilerleme kuralı gereği düşürüldüyse İlerleme o harekette hesaplanmaz.
     */
    private SessionScore.Result score(long workoutId) {
        Map<Long, ExerciseContext> contexts = contexts(workoutId, false);
        List<SessionScore.ExerciseInput> inputs = new ArrayList<>();
        for (WorkoutExerciseWithSets x : dao.getExercises(workoutId)) {
            List<ExerciseSet> done = new ArrayList<>();
            for (ExerciseSet s : x.sets) {
                if (s.done) done.add(s);
            }
            done.sort((a, b) -> Integer.compare(a.position, b.position));
            List<SetRecord> sets = new ArrayList<>();
            for (ExerciseSet s : done) sets.add(new SetRecord(s.weightKg, s.reps));
            ExerciseContext context = contexts.get(x.exercise.id);
            int lower = x.exercise.lowerBound != null
                    ? x.exercise.lowerBound : TrainingStyle.VOLUME.defaultLowerBound();
            boolean decrease = context != null && context.progression.change == Progression.Change.DECREASE;
            inputs.add(new SessionScore.ExerciseInput(x.exercise.plannedSets, x.exercise.targetWeightKg,
                    lower, x.info != null && x.info.isBodyweight, sets,
                    context != null ? context.previous : null, decrease));
        }
        return SessionScore.compute(inputs);
    }

    /**
     * Antrenmandaki her hareket için (anahtar: workout_exercises id) bu antrenmandan önceki son kayıt
     * ve ilerleme kuralının sonucu. Antrenman ekranındaki "Geçen:" satırı ve açıklama için.
     */
    public void loadContexts(long workoutId, Callback<Map<Long, ExerciseContext>> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(contexts(workoutId, false));
            } catch (RuntimeException e) {
                Log.e(TAG, "Geçmiş okunamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** Bu antrenman da sayılarak bir sonraki seansın hedefleri (özet ekranı için). */
    public void loadNextTargets(long workoutId, Callback<Map<Long, ExerciseContext>> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(contexts(workoutId, true));
            } catch (RuntimeException e) {
                Log.e(TAG, "Sonraki hedefler hesaplanamadı", e);
                callback.onComplete(null);
            }
        });
    }

    private Map<Long, ExerciseContext> contexts(long workoutId, boolean includeThisWorkout) {
        Map<Long, ExerciseContext> result = new HashMap<>();
        Workout workout = dao.findById(workoutId);
        if (workout == null) return result;
        long maxIdSameDay = includeThisWorkout ? workoutId : workoutId - 1;
        for (WorkoutExerciseWithSets item : dao.getExercises(workoutId)) {
            WorkoutExercise we = item.exercise;
            List<PreviousSessionRow> rows = dao.previousSessions(workout.userId, we.exerciseId,
                    workout.date, maxIdSameDay, HISTORY_LIMIT);
            List<SessionRecord> history = toRecords(rows);
            ProgramExercise plan = we.programExerciseId != null
                    ? db.programDao().findExercise(we.programExerciseId) : null;
            Rule rule = ruleFor(item.info, plan);
            Progression.Result progression = Progression.target(history, rule.bodyweight,
                    rule.startWeightKg, rule.incrementKg);
            SessionRecord previous = history.isEmpty() ? null : history.get(0);
            Long previousDate = rows.isEmpty() ? null : rows.get(0).sessionDate;
            result.put(we.id, new ExerciseContext(previous, previousDate, progression));
        }
        return result;
    }

    /** Geçmiş satırlarını ilerleme kuralının girdisine çevirir (setleri olmayan kayıt atlanır). */
    private List<SessionRecord> toRecords(List<PreviousSessionRow> rows) {
        List<SessionRecord> records = new ArrayList<>();
        for (PreviousSessionRow row : rows) {
            List<SetRecord> sets = new ArrayList<>();
            for (ExerciseSet set : dao.doneSets(row.exercise.id)) sets.add(new SetRecord(set.weightKg, set.reps));
            if (sets.isEmpty()) continue;
            int upper = row.exercise.upperThreshold != null
                    ? row.exercise.upperThreshold : TrainingStyle.VOLUME.upperThreshold;
            int lower = row.exercise.lowerBound != null
                    ? row.exercise.lowerBound : TrainingStyle.VOLUME.defaultLowerBound();
            records.add(new SessionRecord(sets, row.exercise.plannedSets, upper, lower));
        }
        return records;
    }

    /**
     * İlerleme kuralı girdileri. Artış adımı: programdaki hareketse programdaki değer; değilse
     * gömülü listedeki değer; o da yoksa varsayılan (2,5 kg).
     */
    private Rule ruleFor(Exercise exercise, @Nullable ProgramExercise plan) {
        Rule rule = new Rule();
        rule.bodyweight = exercise != null && exercise.isBodyweight;
        if (plan != null) {
            rule.startWeightKg = plan.startWeightKg;
            rule.incrementKg = plan.incrementKg;
            return rule;
        }
        ExerciseInfo info = exercise != null && exercise.wgerId != null ? seed().get(exercise.wgerId) : null;
        rule.incrementKg = info != null ? info.incrementKg : Constants.DEFAULT_INCREMENT_KG;
        return rule;
    }

    /** Plan dışı hareketin stili: gömülü listedeyse programdaki kuralla aynı, değilse Hacim. */
    private TrainingStyle freeStyle(long userId, Exercise exercise) {
        ExerciseInfo info = exercise.wgerId != null ? seed().get(exercise.wgerId) : null;
        if (info == null) return TrainingStyle.VOLUME;
        Profile profile = db.profileDao().findByUserId(userId);
        Focus focus = profile != null ? profile.focus : Focus.HYPERTROPHY;
        return ProgramGenerator.defaultStyle(focus, info);
    }

    /** Gömülü hareketler, wger kimliğine göre (SeedLoader bir kez okuyup bellekte tutar). */
    private Map<Integer, ExerciseInfo> seed() {
        return seedLoader.readExercisesByWgerId();
    }
}
