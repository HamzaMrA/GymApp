package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.entity.TrainingStyle;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Program üretim kuralları: hareket/set sayısı, stil, başlangıç ağırlığı. */
public class ProgramGeneratorTest {

    private static ExerciseInfo info(String key, boolean mainLift, boolean bodyweight, double increment) {
        ExerciseInfo e = new ExerciseInfo();
        e.key = key;
        e.mainLift = mainLift;
        e.bodyweight = bodyweight;
        e.incrementKg = increment;
        return e;
    }

    private final Map<String, ExerciseInfo> exercises = new HashMap<>();
    private final List<TemplateDay> days;

    public ProgramGeneratorTest() {
        exercises.put("bench", info("bench", true, false, 2.5));
        exercises.put("row", info("row", true, false, 2.5));
        exercises.put("pullup", info("pullup", false, true, 2.5));
        exercises.put("fly", info("fly", false, false, 2.5));
        exercises.put("curl", info("curl", false, false, 2.5));
        exercises.put("raise", info("raise", false, false, 2));
        days = Collections.singletonList(new TemplateDay("Upper A",
                Arrays.asList("bench", "row", "pullup", "fly", "curl", "raise")));
    }

    @Test
    public void beginner_takesFirstFour_twoSets() {
        ProgramPlan plan = ProgramGenerator.generate(SplitType.UPPER_LOWER, Experience.BEGINNER,
                Focus.HYPERTROPHY, days, exercises, Collections.emptyMap());
        List<ProgramPlan.Item> items = plan.days.get(0).exercises;
        assertEquals(4, items.size());
        for (ProgramPlan.Item item : items) assertEquals(2, item.setCount);
    }

    @Test
    public void advanced_takesSix_firstTwoGetExtraSet() {
        ProgramPlan plan = ProgramGenerator.generate(SplitType.UPPER_LOWER, Experience.ADVANCED,
                Focus.HYPERTROPHY, days, exercises, Collections.emptyMap());
        List<ProgramPlan.Item> items = plan.days.get(0).exercises;
        assertEquals(6, items.size());
        assertEquals(4, items.get(0).setCount);
        assertEquals(4, items.get(1).setCount);
        assertEquals(3, items.get(2).setCount);
    }

    @Test
    public void strengthFocus_onlyMainLiftsGetStrengthStyle() {
        ProgramPlan plan = ProgramGenerator.generate(SplitType.UPPER_LOWER, Experience.INTERMEDIATE,
                Focus.STRENGTH, days, exercises, Collections.emptyMap());
        List<ProgramPlan.Item> items = plan.days.get(0).exercises;
        assertEquals(TrainingStyle.STRENGTH, items.get(0).style); // bench (ana)
        assertEquals(TrainingStyle.STRENGTH, items.get(1).style); // row (ana)
        assertEquals(TrainingStyle.VOLUME, items.get(3).style);   // fly (yardımcı)
    }

    @Test
    public void beginner_getsAlternative_andNoDuplicates() {
        ExerciseInfo pullup = info("pullup2", false, true, 2.5);
        pullup.beginnerAlternative = "pulldown";
        exercises.put("pullup2", pullup);
        exercises.put("pulldown", info("pulldown", false, false, 2.5));
        List<TemplateDay> template = Collections.singletonList(new TemplateDay("Pull",
                Arrays.asList("pullup2", "pulldown", "row", "curl", "fly")));

        List<ProgramPlan.Item> beginner = ProgramGenerator.generate(SplitType.PPL, Experience.BEGINNER,
                Focus.HYPERTROPHY, template, exercises, Collections.emptyMap()).days.get(0).exercises;
        // Pull-up → Pulldown; şablondaki ikinci Pulldown atlanır, yerine sıradaki gelir
        assertEquals(Arrays.asList("pulldown", "row", "curl", "fly"), keys(beginner));

        List<ProgramPlan.Item> intermediate = ProgramGenerator.generate(SplitType.PPL, Experience.INTERMEDIATE,
                Focus.HYPERTROPHY, template, exercises, Collections.emptyMap()).days.get(0).exercises;
        assertEquals("pullup2", intermediate.get(0).key); // alternatif sadece yeni başlayanda
    }

    @Test
    public void volumeStyle_overridesHypertrophy_butNotStrengthFocus() {
        ExerciseInfo deadlift = info("deadlift2", true, false, 5);
        deadlift.volumeStyle = TrainingStyle.HEAVY;
        exercises.put("deadlift2", deadlift);
        List<TemplateDay> template = Collections.singletonList(new TemplateDay("Pull",
                Arrays.asList("deadlift2", "row", "curl", "fly")));

        assertEquals(TrainingStyle.HEAVY, ProgramGenerator.generate(SplitType.PPL, Experience.BEGINNER,
                Focus.HYPERTROPHY, template, exercises, Collections.emptyMap()).days.get(0).exercises.get(0).style);
        assertEquals(TrainingStyle.STRENGTH, ProgramGenerator.generate(SplitType.PPL, Experience.BEGINNER,
                Focus.STRENGTH, template, exercises, Collections.emptyMap()).days.get(0).exercises.get(0).style);
    }

    private static List<String> keys(List<ProgramPlan.Item> items) {
        List<String> keys = new java.util.ArrayList<>();
        for (ProgramPlan.Item item : items) keys.add(item.key);
        return keys;
    }

    @Test
    public void startWeights_knownLift_bodyweight_calibration() {
        Map<String, KnownLift> lifts = new HashMap<>();
        lifts.put("bench", new KnownLift(80, 8));
        ProgramPlan plan = ProgramGenerator.generate(SplitType.UPPER_LOWER, Experience.INTERMEDIATE,
                Focus.HYPERTROPHY, days, exercises, lifts);
        List<ProgramPlan.Item> items = plan.days.get(0).exercises;
        assertEquals(65.0, items.get(0).startWeightKg, 1e-9); // bilinen kaldırış
        assertNull(items.get(1).startWeightKg);                // bilinmiyor → kalibrasyon
        assertEquals(0.0, items.get(2).startWeightKg, 1e-9);  // vücut ağırlığı → ek ağırlık 0
    }
}
