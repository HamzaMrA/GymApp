package com.hamza.gymapp.logic.nutrition;

import com.hamza.gymapp.Constants;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kalori hesabındaki aktivite düzeyinin dayanağı: haftalık antrenman günü (kayıtlardan ölçülür,
 * kayıt geçmişi kısaysa profildeki tahmin kullanılır) ve son 7 günün ortalama adımı.
 */
public final class ActivityEstimate {

    /** Ölçüm penceresi (gün) ve ölçülen sıklığa güvenmek için gereken en kısa geçmiş */
    static final int WINDOW_DAYS = 28;
    static final int MIN_HISTORY_DAYS = 14;

    /** Haftalık antrenman günü (ölçülen değer kesirli olabilir) */
    public final double trainingDaysPerWeek;
    /** true: kayıtlardan ölçüldü; false: profildeki tahmin */
    public final boolean measured;
    /** Son 7 günün (bugün hariç) ortalama adımı; yeterli ölçüm yoksa null */
    public final Integer averageSteps;
    public final ActivityLevel level;

    private ActivityEstimate(double trainingDaysPerWeek, boolean measured, Integer averageSteps) {
        this.trainingDaysPerWeek = trainingDaysPerWeek;
        this.measured = measured;
        this.averageSteps = averageSteps;
        this.level = ActivityLevel.fromTrainingDays(trainingDaysPerWeek).adjustForSteps(averageSteps);
    }

    /**
     * @param completedDates   son WINDOW_DAYS gündeki tamamlanmış antrenman tarihleri (epoch günü)
     * @param firstCompleted   kullanıcının ilk tamamlanmış antrenmanının tarihi; hiç yoksa null
     * @param weeklyEstimate   profildeki haftalık gün tahmini
     * @param stepsByDay       gün → adım (bugün dahil olabilir; bugün eksik gün olduğu için sayılmaz)
     */
    public static ActivityEstimate of(List<Long> completedDates, Long firstCompleted, int weeklyEstimate,
                                      Map<Long, Integer> stepsByDay, long today) {
        double days = weeklyEstimate;
        boolean measured = false;
        if (firstCompleted != null && today - firstCompleted >= MIN_HISTORY_DAYS) {
            long windowStart = Math.max(today - WINDOW_DAYS + 1, firstCompleted);
            long windowDays = today - windowStart + 1;
            Set<Long> distinct = new HashSet<>();
            for (long date : completedDates) {
                if (date >= windowStart && date <= today) distinct.add(date);
            }
            days = distinct.size() * 7.0 / windowDays;
            measured = true;
        }
        return new ActivityEstimate(days, measured, averageSteps(stepsByDay, today));
    }

    /** Son 7 günde (bugün hariç) en az STEP_MIN_DAYS gün ölçüm varsa o günlerin ortalaması */
    static Integer averageSteps(Map<Long, Integer> stepsByDay, long today) {
        long total = 0;
        int count = 0;
        for (long day = today - 7; day < today; day++) {
            Integer steps = stepsByDay.get(day);
            if (steps == null || steps <= 0) continue;
            total += steps;
            count++;
        }
        if (count < Constants.STEP_MIN_DAYS) return null;
        return (int) Math.round((double) total / count);
    }
}
