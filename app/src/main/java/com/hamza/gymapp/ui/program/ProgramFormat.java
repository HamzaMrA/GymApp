package com.hamza.gymapp.ui.program;

import android.content.Context;

import androidx.annotation.Nullable;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.ui.ArrayLabels;
import com.hamza.gymapp.ui.FormUtils;

import java.util.Map;

/** Program satırlarını ekrana yazılacak metne çevirir. */
public final class ProgramFormat {

    private ProgramFormat() {
    }

    /**
     * "3 × 6–12 · Hacim · 65 kg" gibi: set sayısı × tekrar aralığı (alt sınır–üst eşik), stil ve
     * bir sonraki antrenmandaki hedef ağırlık (ProgramTargets). Hedef yoksa "ağırlık ilk
     * antrenmanda"; hedefler henüz hesaplanmadıysa ağırlık kısmı yazılmaz.
     */
    public static String detail(Context context, ProgramRow row, @Nullable Map<Long, Double> targets) {
        String style = ArrayLabels.of(context, R.array.style_labels, row.style.ordinal());
        String plan = context.getString(R.string.program_exercise_detail, row.setCount,
                row.style.lowerBound(row.lowerBoundOverride), row.style.upperThreshold, style);
        if (targets == null || !targets.containsKey(row.programExerciseId)) return plan;

        Double target = targets.get(row.programExerciseId);
        String load;
        if (row.isBodyweight) {
            load = (target == null || target == 0)
                    ? context.getString(R.string.load_bodyweight)
                    : "+" + FormUtils.formatKg(target);
        } else if (target == null) {
            load = context.getString(R.string.load_calibration);
        } else {
            load = FormUtils.formatKg(target);
        }
        return context.getString(R.string.program_exercise_with_load, plan, load);
    }
}
