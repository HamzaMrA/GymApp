package com.hamza.gymapp.logic.nutrition;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.entity.Goal;
import com.hamza.gymapp.data.entity.Sex;

import java.util.EnumSet;

/**
 * Günlük kalori ve makro hedefi.
 * <ol>
 *   <li>Bazal metabolizma: Mifflin-St Jeor (10 × kilo + 6,25 × boy − 5 × yaş, erkekte +5, kadında −161).</li>
 *   <li>Bakım kalorisi: bazal × aktivite katsayısı.</li>
 *   <li>Hedef: bakım kalorisi hedefe göre yüzde değişir, kullanıcının uyguladığı ek değişiklik eklenir;
 *       sonuç bazal metabolizmanın ve cinsiyete göre sabit tabanın altına inmez.</li>
 *   <li>Protein g/kg ile, yağ kalorinin %25'i (en az 0,6 g/kg), karbonhidrat kalan kaloriden.</li>
 * </ol>
 */
public final class NutritionCalculator {

    private static final int KCAL_PER_G_PROTEIN = 4;
    private static final int KCAL_PER_G_CARB = 4;
    private static final int KCAL_PER_G_FAT = 9;

    private NutritionCalculator() {
    }

    /** Hesabın girdileri */
    public static final class Input {
        public final Sex sex;
        public final int age;
        public final int heightCm;
        public final double weightKg;
        public final Goal goal;
        public final ActivityLevel activity;
        /** Kilo eğilimine göre uygulanan ek değişiklik (kcal, eksi olabilir) */
        public final int adjustment;

        public Input(Sex sex, int age, int heightCm, double weightKg, Goal goal, ActivityLevel activity,
                     int adjustment) {
            this.sex = sex;
            this.age = age;
            this.heightCm = heightCm;
            this.weightKg = weightKg;
            this.goal = goal;
            this.activity = activity;
            this.adjustment = adjustment;
        }
    }

    public static NutritionPlan calculate(Input in) {
        EnumSet<NutritionPlan.Notice> notices = EnumSet.noneOf(NutritionPlan.Notice.class);
        double bmr = bmr(in.sex, in.age, in.heightCm, in.weightKg);
        double maintenance = bmr * in.activity.factor;
        int goalPercent = goalPercent(in.goal);
        double target = maintenance * (100 + goalPercent) / 100.0 + in.adjustment;

        double floor = Math.max(bmr, in.sex == Sex.MALE ? Constants.CALORIE_FLOOR_MALE : Constants.CALORIE_FLOOR_FEMALE);
        if (target < floor) {
            target = floor;
            notices.add(NutritionPlan.Notice.CALORIE_FLOOR);
        }
        int calories = (int) (Math.round(target / 10.0) * 10);

        double heightM = in.heightCm / 100.0;
        double bmi = in.weightKg / (heightM * heightM);
        if (in.age < Constants.ADULT_AGE) notices.add(NutritionPlan.Notice.UNDER_ADULT_AGE);
        if (bmi < Constants.UNDERWEIGHT_BMI && in.goal == Goal.CUT) notices.add(NutritionPlan.Notice.UNDERWEIGHT_CUT);

        // Yağ dokusu protein ihtiyacını artırmaz: VKİ yüksekse referans kilo kullanılır
        double proteinWeight = in.weightKg;
        if (bmi >= Constants.PROTEIN_REFERENCE_BMI_LIMIT) {
            proteinWeight = Constants.PROTEIN_REFERENCE_BMI * heightM * heightM;
            notices.add(NutritionPlan.Notice.PROTEIN_REFERENCE_WEIGHT);
        }
        double proteinPerKg = proteinPerKg(in.goal);
        int protein = (int) Math.round(proteinPerKg * proteinWeight);
        int fat = (int) Math.round(Math.max(calories * Constants.FAT_CALORIE_SHARE / KCAL_PER_G_FAT,
                Constants.FAT_MIN_PER_KG * in.weightKg));
        int carb = (int) Math.max(0, Math.round(
                (calories - protein * KCAL_PER_G_PROTEIN - fat * KCAL_PER_G_FAT) / (double) KCAL_PER_G_CARB));

        // Öğün başına en fazla ~0,55 g/kg olacak kadar öğüne bölünür; gramın yuvarlanmasından gelen
        // küçük fark (4,01 öğün gibi) fazladan öğün çıkarmasın diye 0,05 pay bırakılır
        double maxPerMeal = Constants.PROTEIN_PER_MEAL_PER_KG * proteinWeight;
        int meals = (int) Math.ceil(protein / maxPerMeal - 0.05);
        meals = Math.max(Constants.MEALS_MIN, Math.min(Constants.MEALS_MAX, meals));
        int perMeal = (int) Math.round((double) protein / meals);

        return new NutritionPlan((int) Math.round(bmr), (int) Math.round(maintenance), goalPercent,
                in.adjustment, calories, protein, fat, carb, proteinPerKg, proteinWeight, bmi, meals, perMeal,
                notices);
    }

    /** Mifflin-St Jeor bazal metabolizma (kcal/gün) */
    static double bmr(Sex sex, int age, int heightCm, double weightKg) {
        double base = 10 * weightKg + 6.25 * heightCm - 5 * age;
        return sex == Sex.MALE ? base + 5 : base - 161;
    }

    static int goalPercent(Goal goal) {
        switch (goal) {
            case BULK:
                return Constants.BULK_CALORIE_PERCENT;
            case CUT:
                return Constants.CUT_CALORIE_PERCENT;
            default:
                return Constants.RECOMP_CALORIE_PERCENT;
        }
    }

    static double proteinPerKg(Goal goal) {
        switch (goal) {
            case BULK:
                return Constants.PROTEIN_PER_KG_BULK;
            case CUT:
                return Constants.PROTEIN_PER_KG_CUT;
            default:
                return Constants.PROTEIN_PER_KG_RECOMP;
        }
    }
}
