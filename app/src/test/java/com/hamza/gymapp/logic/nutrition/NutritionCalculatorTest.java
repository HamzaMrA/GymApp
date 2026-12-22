package com.hamza.gymapp.logic.nutrition;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hamza.gymapp.data.entity.Goal;
import com.hamza.gymapp.data.entity.Sex;

import org.junit.Test;

/** Kalori ve makro hesabı: Mifflin-St Jeor, hedef yüzdesi, alt sınır, protein/yağ/karbonhidrat. */
public class NutritionCalculatorTest {

    private static NutritionPlan plan(Sex sex, int age, int height, double weight, Goal goal,
                                      ActivityLevel level, int adjustment) {
        return NutritionCalculator.calculate(
                new NutritionCalculator.Input(sex, age, height, weight, goal, level, adjustment));
    }

    @Test
    public void maleRecompModerate() {
        // Bazal: 780 + 1112,5 − 130 + 5 = 1767,5; bakım ×1,55 = 2739,6
        NutritionPlan p = plan(Sex.MALE, 26, 178, 78, Goal.RECOMP, ActivityLevel.MODERATE, 0);
        assertEquals(1768, p.bmr);
        assertEquals(2740, p.maintenance);
        assertEquals(2740, p.calories);
        assertEquals(156, p.proteinG);          // 2,0 g/kg
        assertEquals(76, p.fatG);               // %25 → 76,1 g
        assertEquals(358, p.carbG);             // (2740 − 624 − 684) / 4
        assertEquals(4, p.meals);
        assertEquals(39, p.proteinPerMealG);
        assertTrue(p.notices.isEmpty());
    }

    @Test
    public void cutIsRaisedToFloor() {
        // Bazal 1239; bakım 1486,8; −%20 = 1189 → taban max(1239, 1200)
        NutritionPlan p = plan(Sex.FEMALE, 20, 160, 50, Goal.CUT, ActivityLevel.SEDENTARY, 0);
        assertEquals(1240, p.calories);
        assertTrue(p.notices.contains(NutritionPlan.Notice.CALORIE_FLOOR));
        assertEquals(110, p.proteinG);          // 2,2 g/kg
        assertEquals(34, p.fatG);               // %25 = 34,4 g > 0,6 g/kg = 30 g
    }

    @Test
    public void underweightCutAndMinorAreWarned() {
        NutritionPlan p = plan(Sex.MALE, 17, 175, 55, Goal.CUT, ActivityLevel.LIGHT, 0);
        assertTrue(p.notices.contains(NutritionPlan.Notice.UNDERWEIGHT_CUT));
        assertTrue(p.notices.contains(NutritionPlan.Notice.UNDER_ADULT_AGE));
        NutritionPlan bulk = plan(Sex.MALE, 17, 175, 55, Goal.BULK, ActivityLevel.LIGHT, 0);
        assertFalse(bulk.notices.contains(NutritionPlan.Notice.UNDERWEIGHT_CUT));
    }

    @Test
    public void highBmiUsesReferenceWeightForProtein() {
        // VKİ 37: protein VKİ 25'in kilosuna göre (25 × 1,8² = 81 kg)
        NutritionPlan p = plan(Sex.MALE, 35, 180, 120, Goal.RECOMP, ActivityLevel.LIGHT, 0);
        assertTrue(p.notices.contains(NutritionPlan.Notice.PROTEIN_REFERENCE_WEIGHT));
        assertEquals(81, p.proteinWeightKg, 0.001);
        assertEquals(162, p.proteinG);
    }

    @Test
    public void bulkAddsPercentAndAdjustment() {
        NutritionPlan base = plan(Sex.MALE, 26, 178, 78, Goal.BULK, ActivityLevel.MODERATE, 0);
        assertEquals(3010, base.calories);      // 2739,6 × 1,1 = 3013,6
        assertEquals(10, base.goalPercent);
        NutritionPlan adjusted = plan(Sex.MALE, 26, 178, 78, Goal.BULK, ActivityLevel.MODERATE, 150);
        assertEquals(3160, adjusted.calories);
        assertEquals(140, adjusted.proteinG);   // 1,8 g/kg
    }
}
