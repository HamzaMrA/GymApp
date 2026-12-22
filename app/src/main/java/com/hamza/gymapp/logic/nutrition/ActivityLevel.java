package com.hamza.gymapp.logic.nutrition;

import com.hamza.gymapp.Constants;

/**
 * Günlük aktivite düzeyi ve bazal metabolizmanın çarpılacağı katsayı (yaygın kullanılan
 * Harris-Benedict aktivite katsayıları). Düzey haftalık antrenman gününden bulunur; yeterli
 * adım verisi varsa ortalama adım sayısı düzeyi bir kademe artırır veya azaltır.
 */
public enum ActivityLevel {
    /** Antrenman yok */
    SEDENTARY(1.2),
    /** Haftada 1–2 gün */
    LIGHT(1.375),
    /** Haftada 3–5 gün */
    MODERATE(1.55),
    /** Haftada 6–7 gün */
    HIGH(1.725);

    public final double factor;

    ActivityLevel(double factor) {
        this.factor = factor;
    }

    /** Haftalık ortalama antrenman gününe göre düzey (ölçülen değer kesirli olabilir: 3,5 gün). */
    public static ActivityLevel fromTrainingDays(double daysPerWeek) {
        if (daysPerWeek < 0.5) return SEDENTARY;
        if (daysPerWeek < 2.5) return LIGHT;
        if (daysPerWeek < 5.5) return MODERATE;
        return HIGH;
    }

    /**
     * Ortalama günlük adıma göre bir kademe kaydırır: çok yürüyen kullanıcıda antrenman dışı
     * hareket de kaloriyi artırır, çok az yürüyende tersi. Adım verisi yoksa (null) düzey değişmez.
     */
    public ActivityLevel adjustForSteps(Integer averageSteps) {
        if (averageSteps == null) return this;
        ActivityLevel[] all = values();
        if (averageSteps >= Constants.STEPS_ACTIVE) return all[Math.min(ordinal() + 1, all.length - 1)];
        if (averageSteps < Constants.STEPS_SEDENTARY) return all[Math.max(ordinal() - 1, 0)];
        return this;
    }
}
