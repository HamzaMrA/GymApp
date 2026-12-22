package com.hamza.gymapp.ui.nutrition;

import android.content.Context;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.databinding.ViewMacrosBinding;
import com.hamza.gymapp.logic.nutrition.NutritionPlan;
import com.hamza.gymapp.ui.FormUtils;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Beslenme ve adım metinleri (Ana sayfa ve Beslenme ekranı ortak). */
public final class NutritionFormat {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    private NutritionFormat() {
    }

    /** Binlik ayraçlı tam sayı: 2740 → "2.740" */
    public static String thousands(long value) {
        return NumberFormat.getIntegerInstance(TURKISH).format(value);
    }

    /** İşaretli kalori farkı: 150 → "+150", -150 → "−150" */
    public static String signed(int value) {
        if (value > 0) return "+" + thousands(value);
        if (value < 0) return "−" + thousands(-value);
        return "0";
    }

    /** İşaretli ondalık: 0.42 → "+0,4", -1.25 → "−1,3" (tek ondalık) */
    public static String signedDecimal(double value) {
        String text = String.format(TURKISH, "%.1f", Math.abs(value));
        if (text.equals("0,0")) return "0";
        return (value > 0 ? "+" : "−") + text;
    }

    public static String kcal(Context context, int kcal) {
        return context.getString(R.string.nutrition_kcal, thousands(kcal));
    }

    /** Üç makro sütununu doldurur */
    public static void bindMacros(Context context, ViewMacrosBinding macros, NutritionPlan plan) {
        macros.textProtein.setText(context.getString(R.string.nutrition_grams, plan.proteinG));
        macros.textCarb.setText(context.getString(R.string.nutrition_grams, plan.carbG));
        macros.textFat.setText(context.getString(R.string.nutrition_grams, plan.fatG));
    }

    /** Ölçü satırı: "Bel 84 · Göğüs 100 · Kol 36 cm"; ölçü yoksa boş metin */
    public static String measures(Context context, BodyEntry entry) {
        List<String> parts = new ArrayList<>();
        if (entry.waistCm != null) {
            parts.add(context.getString(R.string.nutrition_measure_waist, FormUtils.formatNumber(entry.waistCm)));
        }
        if (entry.chestCm != null) {
            parts.add(context.getString(R.string.nutrition_measure_chest, FormUtils.formatNumber(entry.chestCm)));
        }
        if (entry.armCm != null) {
            parts.add(context.getString(R.string.nutrition_measure_arm, FormUtils.formatNumber(entry.armCm)));
        }
        if (parts.isEmpty()) return "";
        return String.join(" · ", parts) + " " + context.getString(R.string.suffix_cm);
    }
}
