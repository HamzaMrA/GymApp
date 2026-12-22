package com.hamza.gymapp.ui.nutrition;

import android.app.Application;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.StepDay;
import com.hamza.gymapp.data.repository.BodyRepository;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.logic.nutrition.ActivityEstimate;
import com.hamza.gymapp.logic.nutrition.NutritionCalculator;
import com.hamza.gymapp.logic.nutrition.NutritionPlan;
import com.hamza.gymapp.logic.nutrition.WeightTrend;
import com.hamza.gymapp.ui.DateFormats;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Beslenme hesabının girdilerini (profil, kilo kayıtları, adımlar, antrenman günleri, kalori
 * değişikliği) birleştirir; herhangi biri değişince hesap yenilenir. Ana sayfa ve Beslenme ekranı
 * aynı sonucu kullanır.
 */
public class NutritionSource {

    /** Ekranların kullandığı sonuç */
    public static final class State {
        public final Profile profile;
        public final NutritionPlan plan;
        public final ActivityEstimate activity;
        public final WeightTrend trend;
        /** Hesapta kullanılan kilo ve kaynağı (true: son 7 günün tartı ortalaması, false: profil) */
        public final double weightKg;
        public final boolean weightFromAverage;
        /** Bugünkü adım; kayıt yoksa 0 */
        public final int stepsToday;
        /** Tüm kilo/ölçü kayıtları, yeniden eskiye */
        public final List<BodyEntry> entries;

        State(Profile profile, NutritionPlan plan, ActivityEstimate activity, WeightTrend trend,
              double weightKg, boolean weightFromAverage, int stepsToday, List<BodyEntry> entries) {
            this.profile = profile;
            this.plan = plan;
            this.activity = activity;
            this.trend = trend;
            this.weightKg = weightKg;
            this.weightFromAverage = weightFromAverage;
            this.stepsToday = stepsToday;
            this.entries = entries;
        }
    }

    /** Antrenman günü ölçüm penceresi ve adım ortalaması için geriye bakılan gün */
    private static final int COMPLETED_WINDOW_DAYS = 28;
    private static final int STEP_WINDOW_DAYS = 7;

    private final UserSettings settings;
    private final MediatorLiveData<State> state = new MediatorLiveData<>();

    @Nullable
    private Profile profile;
    private List<BodyEntry> entries;
    private List<StepDay> steps;
    private List<Long> completedDates;
    @Nullable
    private Long firstCompleted;
    private boolean firstLoaded;

    public NutritionSource(Application application, long userId) {
        settings = new UserSettings(application, userId);
        BodyRepository body = new BodyRepository(application);
        long today = DateFormats.today();
        state.addSource(new ProfileRepository(application).observeProfile(userId), p -> {
            profile = p;
            recompute();
        });
        state.addSource(body.observeEntries(userId), list -> {
            entries = list;
            recompute();
        });
        state.addSource(body.observeSteps(userId, today - STEP_WINDOW_DAYS), list -> {
            steps = list;
            recompute();
        });
        state.addSource(body.observeCompletedDates(userId, today - COMPLETED_WINDOW_DAYS + 1), list -> {
            completedDates = list;
            recompute();
        });
        state.addSource(body.observeFirstCompletedDate(userId), date -> {
            firstCompleted = date;
            firstLoaded = true;
            recompute();
        });
    }

    public LiveData<State> get() {
        return state;
    }

    /** Kalori değişikliği uygulandığında (ayar veritabanında olmadığı için elle) yeniden hesaplanır */
    public void refresh() {
        recompute();
    }

    private void recompute() {
        if (profile == null || entries == null || steps == null || completedDates == null || !firstLoaded) return;
        long today = DateFormats.today();

        List<WeightTrend.Point> points = new ArrayList<>();
        for (BodyEntry e : entries) {
            if (e.weightKg != null) points.add(new WeightTrend.Point(e.date, e.weightKg));
        }
        WeightTrend trend = WeightTrend.of(points, today);
        boolean fromAverage = trend.currentAverage != null;
        double weight = fromAverage ? trend.currentAverage : profile.weightKg;

        Map<Long, Integer> stepsByDay = new HashMap<>();
        for (StepDay day : steps) stepsByDay.put(day.date, day.steps);
        ActivityEstimate activity = ActivityEstimate.of(completedDates, firstCompleted,
                profile.weeklyDaysEstimate, stepsByDay, today);

        int age = LocalDate.now().getYear() - profile.birthYear;
        NutritionPlan plan = NutritionCalculator.calculate(new NutritionCalculator.Input(profile.sex, age,
                profile.heightCm, weight, profile.goal, activity.level, settings.getCalorieAdjustment()));
        Integer todaySteps = stepsByDay.get(today);
        state.setValue(new State(profile, plan, activity, trend, weight, fromAverage,
                todaySteps != null ? todaySteps : 0, Collections.unmodifiableList(entries)));
    }
}
