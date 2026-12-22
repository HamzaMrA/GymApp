package com.hamza.gymapp.ui.nutrition;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.logic.nutrition.WeightTrend;
import com.hamza.gymapp.ui.DateFormats;

/** Beslenme ekranı: hesap sonucu ve kilo eğilimine göre kalori değişikliği. */
public class NutritionViewModel extends AndroidViewModel {

    private final UserSettings settings;
    private final NutritionSource source;

    public NutritionViewModel(@NonNull Application application) {
        super(application);
        long userId = new SessionManager(application).getUserId();
        settings = new UserSettings(application, userId);
        source = new NutritionSource(application, userId);
    }

    public LiveData<NutritionSource.State> getState() {
        return source.get();
    }

    public int getAdjustment() {
        return settings.getCalorieAdjustment();
    }

    /** Son değişiklikten bu yana yeni öneri için gereken süre doldu mu */
    public boolean canSuggest() {
        long last = settings.getCalorieAdjustmentDay();
        return last < 0 || DateFormats.today() - last >= Constants.CALORIE_ADJUST_WAIT_DAYS;
    }

    public long getAdjustmentDay() {
        return settings.getCalorieAdjustmentDay();
    }

    /**
     * Öneriye göre eklenecek değişiklik (kcal); öneri yoksa veya toplam sınırdaysa 0.
     * Toplam değişiklik ±CALORIE_ADJUST_MAX'ı geçmez.
     */
    public int suggestedStep(WeightTrend.Advice advice) {
        int step;
        if (advice == WeightTrend.Advice.INCREASE) step = Constants.CALORIE_ADJUST_STEP;
        else if (advice == WeightTrend.Advice.DECREASE) step = -Constants.CALORIE_ADJUST_STEP;
        else return 0;
        int current = getAdjustment();
        int next = Math.max(-Constants.CALORIE_ADJUST_MAX, Math.min(Constants.CALORIE_ADJUST_MAX, current + step));
        return next - current;
    }

    public void applyAdjustment(int step) {
        settings.setCalorieAdjustment(getAdjustment() + step, DateFormats.today());
        source.refresh();
    }

    public void resetAdjustment() {
        settings.setCalorieAdjustment(0, DateFormats.today());
        source.refresh();
    }
}
