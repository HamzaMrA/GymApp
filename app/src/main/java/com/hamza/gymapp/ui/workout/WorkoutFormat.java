package com.hamza.gymapp.ui.workout;

import android.content.Context;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.score.SessionScore;
import com.hamza.gymapp.logic.workout.Progression;
import com.hamza.gymapp.logic.workout.SessionRecord;
import com.hamza.gymapp.logic.workout.SetRecord;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/** Antrenman ekranlarındaki metinler (hedef, geçen seans, açıklama, set). */
public final class WorkoutFormat {

    private WorkoutFormat() {
    }

    /** Antrenmanın adı: program günü veya "Serbest antrenman" */
    public static String title(Context context, WorkoutListItem workout) {
        return workout.dayName != null ? workout.dayName : context.getString(R.string.workout_free);
    }

    /** "30 Kasım 2026, Pazartesi · başlangıç 18:05" (geriye dönük kayıtta saat yok) */
    public static String subtitle(Context context, WorkoutListItem workout) {
        String date = DateFormats.full(workout.date);
        if (workout.startedAt == null) return date;
        return date + " · " + context.getString(R.string.started_at, DateFormats.time(workout.startedAt));
    }

    /** Toplam hacim: "5.230 kg" (binlik ayırıcıyla, ondalıksız) */
    public static String volume(double kg) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")).format(Math.round(kg)) + " kg";
    }

    /** Set metni: "60×10"; vücut ağırlığında ek ağırlık yoksa sadece tekrar, varsa "+10×8" */
    public static String set(double weightKg, int reps, boolean bodyweight) {
        if (bodyweight) {
            return weightKg == 0 ? String.valueOf(reps) : "+" + FormUtils.formatNumber(weightKg) + "×" + reps;
        }
        return FormUtils.formatNumber(weightKg) + "×" + reps;
    }

    public static String sets(List<SetRecord> sets, boolean bodyweight) {
        StringBuilder text = new StringBuilder();
        for (SetRecord s : sets) {
            if (text.length() > 0) text.append(", ");
            text.append(set(s.weightKg, s.reps, bodyweight));
        }
        return text.toString();
    }

    /** "Tamamlama 100 · Hedef 75 · İlerleme 70" (hesaplanamayan bölüm "—") */
    public static String scoreBreakdown(Context context, SessionScore.Result score) {
        return context.getString(R.string.score_breakdown, part(context, score.completion),
                part(context, score.target), part(context, score.progress));
    }

    private static String part(Context context, @Nullable Integer value) {
        return value != null ? String.valueOf(value) : context.getString(R.string.score_missing);
    }

    /** Yeni rekor satırı: "Bench Press: tahmini 1RM 98,5 kg (önceki 96 kg)" */
    public static String newRecord(Context context, String exerciseName, Records.NewRecord record) {
        switch (record.type) {
            case REPS:
                return context.getString(R.string.record_new_reps, exerciseName,
                        (int) record.value, (int) record.previous);
            case WEIGHT:
                return context.getString(R.string.record_new_weight, exerciseName,
                        FormUtils.formatKg(record.value), FormUtils.formatKg(record.previous));
            case ONE_REP_MAX:
            default:
                return context.getString(R.string.record_new_one_rep_max, exerciseName,
                        FormUtils.formatKg(record.value), FormUtils.formatKg(record.previous));
        }
    }

    /** Seans puanının nasıl hesaplandığını anlatan pencere */
    public static void showScoreInfo(Context context) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.score_info_title)
                .setMessage(R.string.score_info_message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** Hedef yükü: "62,5 kg", "vücut ağırlığı", "+10 kg" veya "ağırlığı sen gir" */
    public static String load(Context context, @Nullable Double targetWeightKg, boolean bodyweight) {
        if (bodyweight) {
            return targetWeightKg == null || targetWeightKg == 0
                    ? context.getString(R.string.load_bodyweight)
                    : "+" + FormUtils.formatKg(targetWeightKg);
        }
        return targetWeightKg == null ? context.getString(R.string.load_enter_weight)
                : FormUtils.formatKg(targetWeightKg);
    }

    /** "Geçen (28 Kas): 60×12, 60×10"; geçmiş yoksa null */
    @Nullable
    public static String previous(Context context, @Nullable WorkoutRepository.ExerciseContext ctx,
                                  boolean bodyweight) {
        if (ctx == null || ctx.previous == null || ctx.previousDate == null) return null;
        return context.getString(R.string.workout_previous, DateFormats.shortDate(ctx.previousDate),
                sets(ctx.previous.sets, bodyweight));
    }

    /** Hedef ağırlığın nedeni (artış, düşüş, kalibrasyon, ek ağırlık bilgisi); yoksa null */
    @Nullable
    public static String note(Context context, @Nullable WorkoutRepository.ExerciseContext ctx) {
        if (ctx == null) return null;
        Progression.Result result = ctx.progression;
        SessionRecord previous = ctx.previous;
        if (result.change == Progression.Change.CALIBRATION) {
            return context.getString(R.string.workout_note_calibration);
        }
        if (previous == null || result.targetWeightKg == null) return null;
        if (result.addWeightTip) {
            return context.getString(R.string.workout_note_add_weight, previous.upperThreshold);
        }
        if (result.change == Progression.Change.INCREASE) {
            double step = result.targetWeightKg - previous.referenceWeight();
            return context.getString(R.string.workout_note_increase, previous.upperThreshold,
                    FormUtils.formatKg(step));
        }
        if (result.change == Progression.Change.DECREASE) {
            return context.getString(R.string.workout_note_decrease, previous.lowerBound);
        }
        return null;
    }
}
