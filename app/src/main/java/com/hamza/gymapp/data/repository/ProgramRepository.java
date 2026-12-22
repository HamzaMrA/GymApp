package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.Program;
import com.hamza.gymapp.data.entity.ProgramDay;
import com.hamza.gymapp.data.entity.ProgramExercise;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.data.seed.SeedLoader;
import com.hamza.gymapp.logic.program.ExerciseInfo;
import com.hamza.gymapp.logic.program.KnownLift;
import com.hamza.gymapp.logic.program.ProgramEditor;
import com.hamza.gymapp.logic.program.ProgramGenerator;
import com.hamza.gymapp.logic.program.ProgramPlan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;

/** Program verisine erişim: program oluşturma, aktif programı izleme ve gün düzenleme. */
public class ProgramRepository {

    private static final String TAG = "ProgramRepository";

    /** Program oluşturma bitince çağrılır (arka plan thread'inden). */
    public interface CreateCallback {
        void onComplete(boolean success);
    }

    private final AppDatabase db;
    private final SeedLoader seedLoader;
    private final ExecutorService executor;

    public ProgramRepository(Context context) {
        db = AppDatabase.getInstance(context);
        seedLoader = new SeedLoader(context);
        executor = AppDatabase.databaseExecutor;
    }

    /**
     * Yeni program oluşturur ve aktif yapar; eskisi arşivlenir. Tohum verisi, profil ve şablon
     * okunur, ProgramGenerator programı üretir, sonuç tek transaction ile yazılır.
     */
    public void createProgram(long userId, int weeklyDays, SplitType split, String programName,
                              Map<String, KnownLift> knownLifts, CreateCallback callback) {
        executor.execute(() -> {
            try {
                createProgramSync(userId, weeklyDays, split, programName, knownLifts);
                callback.onComplete(true);
            } catch (RuntimeException e) {
                Log.e(TAG, "Program oluşturulamadı", e);
                callback.onComplete(false);
            }
        });
    }

    /** createProgram'ın aynı thread'de çalışan hâli (arka plan thread'inden; demo verisi de kullanır). */
    void createProgramSync(long userId, int weeklyDays, SplitType split, String programName,
                           Map<String, KnownLift> knownLifts) {
        seedLoader.syncSeed(db);
        Profile profile = db.profileDao().findByUserId(userId);
        if (profile == null) throw new IllegalStateException("Profil yok");

        Map<String, ExerciseInfo> exercises = seedLoader.readExercises();
        ProgramPlan plan = ProgramGenerator.generate(split, profile.experience, profile.focus,
                seedLoader.readTemplates().get(split), exercises, knownLifts);

        db.runInTransaction(() -> {
            db.programDao().deactivateAll(userId);

            Program program = new Program();
            program.userId = userId;
            program.name = programName;
            program.splitType = split;
            program.isActive = true;
            program.createdAt = System.currentTimeMillis();
            long programId = db.programDao().insertProgram(program);

            for (int d = 0; d < plan.days.size(); d++) {
                ProgramPlan.Day planDay = plan.days.get(d);
                ProgramDay day = new ProgramDay();
                day.programId = programId;
                day.position = d;
                day.name = planDay.name;
                long dayId = db.programDao().insertDay(day);

                List<ProgramExercise> rows = new ArrayList<>();
                for (int i = 0; i < planDay.exercises.size(); i++) {
                    ProgramPlan.Item item = planDay.exercises.get(i);
                    Long exerciseId = db.exerciseDao().findIdByWgerId(exercises.get(item.key).wgerId);
                    if (exerciseId == null) throw new IllegalStateException("Hareket yok: " + item.key);
                    ProgramExercise row = new ProgramExercise();
                    row.programDayId = dayId;
                    row.exerciseId = exerciseId;
                    row.position = i;
                    row.setCount = item.setCount;
                    row.style = item.style;
                    row.incrementKg = item.incrementKg;
                    row.startWeightKg = item.startWeightKg;
                    rows.add(row);
                }
                db.programDao().insertExercises(rows);
            }

            // Gün sayısı profilde tutulur (haftalık hedef, öneriler)
            db.profileDao().updateWeeklyDays(userId, weeklyDays);
        });
    }

    public LiveData<Program> observeActiveProgram(long userId) {
        return db.programDao().observeActive(userId);
    }

    public LiveData<List<ProgramRow>> observeActiveRows(long userId) {
        return db.programDao().observeActiveRows(userId);
    }

    public LiveData<Integer> observeLastCompletedDayPosition(long userId) {
        return db.programDao().observeLastCompletedDayPosition(userId);
    }

    // --- Program günü düzenleme ---
    // Değişiklikler sadece sonraki antrenmanları etkiler: antrenman başlarken plan
    // workout_exercises tablosuna kopyalanır, geçmiş ve devam eden antrenman değişmez.

    /** Düzenleme işleminin sonucu */
    public enum EditResult {
        OK,
        /** Hareket bu günde zaten var */
        DUPLICATE,
        /** Günün son hareketi silinemez */
        LAST_EXERCISE,
        ERROR
    }

    /** İşlem bitince arka plan thread'inden çağrılır. */
    public interface Callback<T> {
        void onComplete(T result);
    }

    /** Hareket ayarları ekranının başlangıç verisi */
    public static final class ExerciseSettings {
        public final ProgramExercise row;
        public final String exerciseName;
        public final boolean bodyweight;
        /** Aynı gündeki tüm hareketler (bu hareket dahil) */
        public final List<Long> dayExerciseIds;

        ExerciseSettings(ProgramExercise row, Exercise exercise, List<Long> dayExerciseIds) {
            this.row = row;
            this.exerciseName = exercise.name;
            this.bodyweight = exercise.isBodyweight;
            this.dayExerciseIds = dayExerciseIds;
        }
    }

    /** Değiştirmek için seçilen hareketin bilgisi */
    public static final class ExerciseChoice {
        public final long exerciseId;
        public final String name;
        public final boolean bodyweight;
        /** Bu hareketin varsayılan artış adımı (gömülü listeden veya varsayılan) */
        public final double defaultIncrementKg;

        ExerciseChoice(Exercise exercise, double defaultIncrementKg) {
            this.exerciseId = exercise.id;
            this.name = exercise.name;
            this.bodyweight = exercise.isBodyweight;
            this.defaultIncrementKg = defaultIncrementKg;
        }
    }

    /** Kaydedilecek hareket ayarları (form doğrulandıktan sonra) */
    public static final class SettingsInput {
        public long exerciseId;
        public int setCount;
        public TrainingStyle style;
        public Integer lowerBoundOverride;
        public double incrementKg;
        /** Dinlenme hedefi: null = stil varsayılanı, 0 = hedef yok, pozitif = özel süre (sn) */
        public Integer restSecondsOverride;
    }

    public LiveData<List<ProgramRow>> observeDayRows(long dayId) {
        return db.programDao().observeDayRows(dayId);
    }

    /**
     * Günün sonuna hareket ekler. Varsayılanlar program üretimiyle aynı: set sayısı deneyimden,
     * stil odaktan ve gömülü bilgiden, artış adımı gömülü listeden (yoksa 2,5 kg).
     */
    public void addExercise(long userId, long dayId, long exerciseId, Callback<EditResult> callback) {
        runEdit(callback, () -> {
            List<ProgramExercise> day = db.programDao().dayExercises(dayId);
            if (ProgramEditor.isDuplicate(exerciseIds(day), exerciseId)) return EditResult.DUPLICATE;
            Exercise exercise = db.exerciseDao().findById(exerciseId);
            if (exercise == null) return EditResult.ERROR;

            Profile profile = db.profileDao().findByUserId(userId);
            Experience experience = profile != null ? profile.experience : Experience.BEGINNER;
            Focus focus = profile != null ? profile.focus : Focus.HYPERTROPHY;
            ExerciseInfo info = seedInfo(exercise);

            ProgramExercise row = new ProgramExercise();
            row.programDayId = dayId;
            row.exerciseId = exerciseId;
            row.position = day.isEmpty() ? 0 : day.get(day.size() - 1).position + 1;
            row.setCount = ProgramEditor.defaultSetCount(experience);
            row.style = ProgramEditor.defaultStyle(focus, info);
            row.incrementKg = ProgramEditor.defaultIncrement(info);
            row.startWeightKg = ProgramEditor.defaultStartWeight(exercise.isBodyweight);
            db.programDao().insertExercise(row);
            return EditResult.OK;
        });
    }

    /** Hareket ayarları ekranı için satırı ve günün hareketlerini okur; bulunamazsa null. */
    public void loadSettings(long programExerciseId, Callback<ExerciseSettings> callback) {
        executor.execute(() -> {
            ExerciseSettings result = null;
            try {
                ProgramExercise row = db.programDao().findExercise(programExerciseId);
                Exercise exercise = row != null ? db.exerciseDao().findById(row.exerciseId) : null;
                if (exercise != null) {
                    result = new ExerciseSettings(row, exercise,
                            exerciseIds(db.programDao().dayExercises(row.programDayId)));
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "Hareket ayarları okunamadı", e);
            }
            callback.onComplete(result);
        });
    }

    /** Seçilen yeni hareketin adı ve varsayılan artış adımı; bulunamazsa null. */
    public void loadChoice(long exerciseId, Callback<ExerciseChoice> callback) {
        executor.execute(() -> {
            ExerciseChoice result = null;
            try {
                Exercise exercise = db.exerciseDao().findById(exerciseId);
                if (exercise != null) {
                    result = new ExerciseChoice(exercise, ProgramEditor.defaultIncrement(seedInfo(exercise)));
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "Hareket okunamadı", e);
            }
            callback.onComplete(result);
        });
    }

    /**
     * Ayarları kaydeder. Hareket değiştiyse aynı günde olmadığı kontrol edilir ve başlangıç
     * ağırlığı sıfırlanır (hedef ağırlık yeni hareketin geçmişinden hesaplanır).
     */
    public void saveSettings(long programExerciseId, SettingsInput input, Callback<EditResult> callback) {
        runEdit(callback, () -> {
            ProgramExercise row = db.programDao().findExercise(programExerciseId);
            if (row == null) return EditResult.ERROR;
            if (row.exerciseId != input.exerciseId) {
                List<Long> others = exerciseIds(db.programDao().dayExercises(row.programDayId));
                others.remove(row.exerciseId);
                if (ProgramEditor.isDuplicate(others, input.exerciseId)) return EditResult.DUPLICATE;
                Exercise exercise = db.exerciseDao().findById(input.exerciseId);
                if (exercise == null) return EditResult.ERROR;
                row.exerciseId = input.exerciseId;
                row.startWeightKg = ProgramEditor.defaultStartWeight(exercise.isBodyweight);
            }
            row.setCount = input.setCount;
            row.style = input.style;
            row.lowerBoundOverride = input.lowerBoundOverride;
            row.incrementKg = input.incrementKg;
            row.restSecondsOverride = input.restSecondsOverride;
            db.programDao().updateExercises(Collections.singletonList(row));
            return EditResult.OK;
        });
    }

    /** Hareketi günden çıkarır (son hareket hariç); kalanların sırası 0'dan yeniden numaralanır. */
    public void deleteExercise(long programExerciseId, Callback<EditResult> callback) {
        runEdit(callback, () -> {
            ProgramExercise row = db.programDao().findExercise(programExerciseId);
            if (row == null) return EditResult.ERROR;
            List<ProgramExercise> day = db.programDao().dayExercises(row.programDayId);
            if (!ProgramEditor.canDelete(day.size())) return EditResult.LAST_EXERCISE;
            db.programDao().deleteExercise(row);
            day.remove(indexOf(day, programExerciseId));
            renumber(day);
            return EditResult.OK;
        });
    }

    /** Hareketi bir sıra yukarı (delta = −1) veya aşağı (+1) taşır. */
    public void moveExercise(long programExerciseId, int delta, Callback<EditResult> callback) {
        runEdit(callback, () -> {
            ProgramExercise row = db.programDao().findExercise(programExerciseId);
            if (row == null) return EditResult.ERROR;
            List<ProgramExercise> day = db.programDao().dayExercises(row.programDayId);
            renumber(ProgramEditor.move(day, indexOf(day, programExerciseId), delta));
            return EditResult.OK;
        });
    }

    /** İşlemi arka planda tek transaction içinde çalıştırır; hata olursa ERROR döner. */
    private void runEdit(Callback<EditResult> callback, Callable<EditResult> edit) {
        executor.execute(() -> {
            EditResult result;
            try {
                result = db.runInTransaction(edit);
            } catch (RuntimeException e) {
                Log.e(TAG, "Program düzenlenemedi", e);
                result = EditResult.ERROR;
            }
            callback.onComplete(result);
        });
    }

    /** Satırların sırasını liste sırasına göre 0, 1, 2 … yapar ve kaydeder. */
    private void renumber(List<ProgramExercise> rows) {
        for (int i = 0; i < rows.size(); i++) rows.get(i).position = i;
        db.programDao().updateExercises(rows);
    }

    private static int indexOf(List<ProgramExercise> rows, long programExerciseId) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).id == programExerciseId) return i;
        }
        return -1;
    }

    private static List<Long> exerciseIds(List<ProgramExercise> rows) {
        List<Long> ids = new ArrayList<>(rows.size());
        for (ProgramExercise row : rows) ids.add(row.exerciseId);
        return ids;
    }

    /** Hareketin gömülü listedeki bilgisi (artış, stil); listede yoksa null. */
    private ExerciseInfo seedInfo(Exercise exercise) {
        if (exercise.wgerId == null) return null;
        return seedLoader.readExercisesByWgerId().get(exercise.wgerId);
    }
}
