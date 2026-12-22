package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.util.Log;

import androidx.annotation.Nullable;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutDao;
import com.hamza.gymapp.data.dao.WorkoutExerciseWithSets;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.Goal;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.ProgramDay;
import com.hamza.gymapp.data.entity.Sex;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.entity.StepDay;
import com.hamza.gymapp.data.seed.SeedLoader;
import com.hamza.gymapp.logic.demo.DemoAthlete;
import com.hamza.gymapp.logic.demo.DemoBody;
import com.hamza.gymapp.logic.demo.DemoSchedule;
import com.hamza.gymapp.logic.program.ExerciseInfo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * Demo hesabı: 8 haftalık örnek veriyle hazır hesap. Her çağrıda eski demo hesabı silinir ve bugüne
 * göre yeniden oluşturulur. Antrenmanlar uygulamanın kendi kurallarıyla açılır (hedef ağırlık, plan
 * kopyası, hazır setler); tekrarları sanal sporcu (DemoAthlete) belirler. Yalnızca debug
 * derlemesinde kullanılır.
 */
public class DemoRepository {

    private static final String TAG = "DemoRepository";

    public static final String DEMO_EMAIL = "demo@example.com";
    static final String DEMO_NAME = "Demo";
    static final String DEMO_PASSWORD = "demo1234";
    /** Sabit tohum: her seferinde aynı tekrarlar üretilir */
    private static final long SEED = 42;
    /** Örnek antrenmanların başladığı saat ve setler arası ortalama süre */
    private static final LocalTime START_TIME = LocalTime.of(18, 0);
    private static final long SET_INTERVAL_MS = 150_000;
    private static final long FINISH_AFTER_LAST_SET_MS = 90_000;
    /** Serbest antrenmanlardaki hareketler (gömülü anahtarlar) */
    private static final String[] FREE_EXERCISES = {"dips", "hanging_leg_raise"};

    /** Sonuç arka plan thread'inden gelir: demo kullanıcısının id'si; hata olursa null. */
    public interface Callback {
        void onComplete(@Nullable Long userId);
    }

    private final Context context;
    private final AppDatabase db;
    private final SeedLoader seedLoader;
    private final UserRepository users;
    private final ProgramRepository programs;
    private final WorkoutRepository workouts;
    private final ExecutorService executor;

    public DemoRepository(Context context) {
        this.context = context.getApplicationContext();
        db = AppDatabase.getInstance(context);
        seedLoader = new SeedLoader(context);
        users = new UserRepository(context);
        programs = new ProgramRepository(context);
        workouts = new WorkoutRepository(context);
        executor = AppDatabase.databaseExecutor;
    }

    /** Demo hesabı yalnızca debug derlemesinde vardır. */
    public static boolean isAvailable(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    /** Eski demo hesabını siler, bugüne göre yeniden oluşturur (arka planda; birkaç saniye sürer). */
    public void recreate(Callback callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(db.runInTransaction(this::recreateSync));
            } catch (RuntimeException e) {
                Log.e(TAG, "Demo hesabı oluşturulamadı", e);
                callback.onComplete(null);
            }
        });
    }

    private long recreateSync() {
        seedLoader.syncSeed(db);
        // Kullanıcı silinince profili, programları ve antrenmanları da silinir (CASCADE)
        db.userDao().deleteByEmail(DEMO_EMAIL);
        long userId = users.insertUserSync(DEMO_NAME, DEMO_EMAIL, DEMO_PASSWORD);
        db.profileDao().upsert(demoProfile(userId));
        insertBodyAndSteps(userId);

        String programName = context.getResources().getStringArray(R.array.split_labels)[SplitType.UPPER_LOWER.ordinal()];
        programs.createProgramSync(userId, 4, SplitType.UPPER_LOWER, programName, DemoAthlete.knownLifts());
        List<ProgramDay> days = db.programDao().activeDays(userId);

        Map<Integer, ExerciseInfo> seedByWgerId = seedLoader.readExercisesByWgerId();
        Map<String, Long> freeExerciseIds = new LinkedHashMap<>();
        for (String key : FREE_EXERCISES) {
            ExerciseInfo info = seedLoader.readExercises().get(key);
            Long id = info != null ? db.exerciseDao().findIdByWgerId(info.wgerId) : null;
            if (id != null) freeExerciseIds.put(key, id);
        }

        DemoAthlete athlete = new DemoAthlete(SEED);
        int nextDay = 0;
        for (DemoSchedule.Session session : DemoSchedule.sessions(LocalDate.now())) {
            Long dayId = session.free ? null : days.get(nextDay++ % days.size()).id;
            long workoutId = workouts.startSync(userId, dayId, session.date.toEpochDay(), false);
            if (session.free) {
                for (long exerciseId : freeExerciseIds.values()) workouts.addExerciseSync(workoutId, exerciseId);
            }
            perform(workoutId, session, athlete, seedByWgerId);
        }
        return userId;
    }

    /** Kilo/ölçü kayıtları ve günlük adımlar; profildeki kilo son tartıya eşitlenir */
    private void insertBodyAndSteps(long userId) {
        LocalDate today = LocalDate.now();
        double lastWeight = 0;
        for (DemoBody.Entry e : DemoBody.entries(today, SEED)) {
            BodyEntry entry = new BodyEntry();
            entry.userId = userId;
            entry.date = e.date.toEpochDay();
            entry.weightKg = e.weightKg;
            entry.waistCm = e.waistCm;
            entry.chestCm = e.chestCm;
            entry.armCm = e.armCm;
            db.bodyDao().insert(entry);
            lastWeight = e.weightKg;
        }
        if (lastWeight > 0) db.bodyDao().updateProfileWeight(userId, lastWeight);
        List<StepDay> days = new ArrayList<>();
        for (Map.Entry<LocalDate, Integer> e : DemoBody.steps(today, SEED).entrySet()) {
            StepDay day = new StepDay();
            day.userId = userId;
            day.date = e.getKey().toEpochDay();
            day.steps = e.getValue();
            days.add(day);
        }
        db.bodyDao().insertStepDays(days);
    }

    private static Profile demoProfile(long userId) {
        Profile profile = new Profile();
        profile.userId = userId;
        profile.birthYear = Year.now().getValue() - 26;
        profile.sex = Sex.MALE;
        profile.heightCm = 178;
        profile.weightKg = 78;
        profile.experience = Experience.INTERMEDIATE;
        profile.weeklyDaysEstimate = 4;
        profile.goal = Goal.RECOMP;
        profile.focus = Focus.HYPERTROPHY;
        return profile;
    }

    /**
     * Antrenmanın setlerini sanal sporcuya göre doldurur ve bitirir; başlangıç/bitiş ve set onay
     * saatlerini yazar (canlı yapılmış gibi görünür: süre, setler arası zaman).
     */
    private void perform(long workoutId, DemoSchedule.Session session, DemoAthlete athlete,
                         Map<Integer, ExerciseInfo> seedByWgerId) {
        WorkoutDao dao = db.workoutDao();
        long startedAt = session.date.atTime(START_TIME).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long time = startedAt;
        List<WorkoutRepository.SetValue> values = new ArrayList<>();
        Map<Long, Long> doneAt = new LinkedHashMap<>();

        List<WorkoutExerciseWithSets> exercises = dao.getExercises(workoutId);
        for (WorkoutExerciseWithSets x : exercises) {
            if (x.info == null || x.info.wgerId == null) continue;
            ExerciseInfo info = seedByWgerId.get(x.info.wgerId);
            if (info == null) continue;
            int upper = x.exercise.upperThreshold != null ? x.exercise.upperThreshold : 12;
            boolean bodyweight = x.info.isBodyweight;
            double oneRepMax = DemoAthlete.oneRepMax(info.key, session.week);
            double weight;
            if (bodyweight) {
                weight = x.exercise.targetWeightKg != null ? x.exercise.targetWeightKg : 0;
            } else if (x.exercise.targetWeightKg != null) {
                weight = x.exercise.targetWeightKg;
            } else {
                weight = DemoAthlete.firstWeight(oneRepMax, upper, info.incrementKg);
            }
            List<ExerciseSet> sets = new ArrayList<>(x.sets);
            sets.sort((a, b) -> Integer.compare(a.position, b.position));
            for (int i = 0; i < sets.size(); i++) {
                int reps = bodyweight
                        ? athlete.bodyweightReps(info.key, session.week, upper, i, session.badDay)
                        : athlete.reps(oneRepMax, weight, upper, i, session.badDay);
                values.add(new WorkoutRepository.SetValue(sets.get(i).id, weight, reps));
                time += SET_INTERVAL_MS;
                doneAt.put(sets.get(i).id, time);
            }
        }
        workouts.finishSync(workoutId, values);
        dao.setTimes(workoutId, startedAt, time + FINISH_AFTER_LAST_SET_MS);
        for (Map.Entry<Long, Long> entry : doneAt.entrySet()) dao.setDoneAt(entry.getKey(), entry.getValue());
    }
}
