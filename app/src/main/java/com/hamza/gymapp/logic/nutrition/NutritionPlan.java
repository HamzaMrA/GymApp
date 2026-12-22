package com.hamza.gymapp.logic.nutrition;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Günlük kalori ve makro hedefi; hesabın ara değerleri ekranda "nasıl hesaplandı" için tutulur. */
public final class NutritionPlan {

    /** Hesapla birlikte gösterilen uyarı ve notlar */
    public enum Notice {
        /** 18 yaş altı: formüller yetişkinler için */
        UNDER_ADULT_AGE,
        /** VKİ 18,5'in altında ve hedef zayıflama */
        UNDERWEIGHT_CUT,
        /** Kalori, alt sınıra yükseltildi */
        CALORIE_FLOOR,
        /** VKİ yüksek: protein referans kiloya göre hesaplandı */
        PROTEIN_REFERENCE_WEIGHT
    }

    /** Bazal metabolizma (Mifflin-St Jeor, kcal) */
    public final int bmr;
    /** Bakım kalorisi: bazal × aktivite katsayısı */
    public final int maintenance;
    /** Hedefin bakım kalorisinden farkı (%) */
    public final int goalPercent;
    /** Kilo eğilimine göre kullanıcının uyguladığı ek değişiklik (kcal) */
    public final int adjustment;
    /** Günlük kalori hedefi (10'a yuvarlı) */
    public final int calories;
    public final int proteinG;
    public final int fatG;
    public final int carbG;
    /** Protein katsayısı (g/kg) ve hesapta kullanılan kilo */
    public final double proteinPerKg;
    public final double proteinWeightKg;
    public final double bmi;
    /** Proteinin bölüneceği öğün sayısı ve öğün başına protein (g) */
    public final int meals;
    public final int proteinPerMealG;
    public final Set<Notice> notices;

    NutritionPlan(int bmr, int maintenance, int goalPercent, int adjustment, int calories,
                  int proteinG, int fatG, int carbG, double proteinPerKg, double proteinWeightKg,
                  double bmi, int meals, int proteinPerMealG, EnumSet<Notice> notices) {
        this.bmr = bmr;
        this.maintenance = maintenance;
        this.goalPercent = goalPercent;
        this.adjustment = adjustment;
        this.calories = calories;
        this.proteinG = proteinG;
        this.fatG = fatG;
        this.carbG = carbG;
        this.proteinPerKg = proteinPerKg;
        this.proteinWeightKg = proteinWeightKg;
        this.bmi = bmi;
        this.meals = meals;
        this.proteinPerMealG = proteinPerMealG;
        this.notices = Collections.unmodifiableSet(notices);
    }
}
