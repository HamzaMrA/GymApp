package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.util.Validator;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** Program günü düzenleme kuralları. */
public class ProgramEditorTest {

    private static ExerciseInfo info(boolean mainLift, double increment, TrainingStyle volumeStyle) {
        ExerciseInfo e = new ExerciseInfo();
        e.mainLift = mainLift;
        e.incrementKg = increment;
        e.volumeStyle = volumeStyle;
        return e;
    }

    @Test
    public void defaults_followProgramGeneration() {
        assertEquals(2, ProgramEditor.defaultSetCount(Experience.BEGINNER));
        assertEquals(3, ProgramEditor.defaultSetCount(Experience.INTERMEDIATE));
        assertEquals(3, ProgramEditor.defaultSetCount(Experience.ADVANCED));

        ExerciseInfo squat = info(true, 5, null);
        ExerciseInfo deadlift = info(true, 5, TrainingStyle.HEAVY);
        assertEquals(TrainingStyle.STRENGTH, ProgramEditor.defaultStyle(Focus.STRENGTH, squat));
        assertEquals(TrainingStyle.VOLUME, ProgramEditor.defaultStyle(Focus.HYPERTROPHY, squat));
        assertEquals(TrainingStyle.HEAVY, ProgramEditor.defaultStyle(Focus.HYPERTROPHY, deadlift));
        // Gömülü listede olmayan hareket
        assertEquals(TrainingStyle.VOLUME, ProgramEditor.defaultStyle(Focus.STRENGTH, null));

        assertEquals(5.0, ProgramEditor.defaultIncrement(squat), 1e-9);
        assertEquals(2.5, ProgramEditor.defaultIncrement(null), 1e-9);

        assertEquals(0.0, ProgramEditor.defaultStartWeight(true), 1e-9);
        assertNull(ProgramEditor.defaultStartWeight(false));
    }

    @Test
    public void duplicateAndLastExerciseRules() {
        List<Long> day = Arrays.asList(4L, 9L, 12L);
        assertTrue(ProgramEditor.isDuplicate(day, 9L));
        assertFalse(ProgramEditor.isDuplicate(day, 10L));

        assertFalse(ProgramEditor.canDelete(1));
        assertTrue(ProgramEditor.canDelete(2));
    }

    @Test
    public void move_swapsWithNeighbour_orKeepsAtEdges() {
        List<String> items = Arrays.asList("a", "b", "c");
        assertEquals(Arrays.asList("b", "a", "c"), ProgramEditor.move(items, 1, -1));
        assertEquals(Arrays.asList("a", "c", "b"), ProgramEditor.move(items, 1, 1));
        assertEquals(items, ProgramEditor.move(items, 0, -1));
        assertEquals(items, ProgramEditor.move(items, 2, 1));
        // Girdi listesi değişmez
        assertEquals(Arrays.asList("a", "b", "c"), items);
    }

    @Test
    public void settingsValidation() {
        assertEquals(Validator.Error.NONE, ProgramEditor.checkSetCount("3"));
        assertEquals(Validator.Error.EMPTY, ProgramEditor.checkSetCount(""));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkSetCount("0"));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkSetCount("11"));

        // Alt sınır boş olabilir; doluysa 1 ile üst eşik arasında
        assertEquals(Validator.Error.NONE, ProgramEditor.checkLowerBound("", TrainingStyle.VOLUME));
        assertEquals(Validator.Error.NONE, ProgramEditor.checkLowerBound("12", TrainingStyle.VOLUME));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkLowerBound("6", TrainingStyle.STRENGTH));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkLowerBound("0", TrainingStyle.HEAVY));

        assertEquals(Validator.Error.NONE, ProgramEditor.checkIncrement("1,25"));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkIncrement("0,25"));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkIncrement("12"));
        assertEquals(Validator.Error.EMPTY, ProgramEditor.checkIncrement(" "));
    }

    @Test
    public void restMode_roundTripsWithStoredValue() {
        assertEquals(ProgramEditor.RestMode.STYLE_DEFAULT, ProgramEditor.restMode(null));
        assertEquals(ProgramEditor.RestMode.NONE, ProgramEditor.restMode(0));
        assertEquals(ProgramEditor.RestMode.CUSTOM, ProgramEditor.restMode(150));

        assertNull(ProgramEditor.restSecondsOverride(ProgramEditor.RestMode.STYLE_DEFAULT, ""));
        assertEquals(Integer.valueOf(0), ProgramEditor.restSecondsOverride(ProgramEditor.RestMode.NONE, ""));
        assertEquals(Integer.valueOf(150), ProgramEditor.restSecondsOverride(ProgramEditor.RestMode.CUSTOM, " 150 "));

        assertEquals(Validator.Error.NONE, ProgramEditor.checkRestSeconds("90"));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkRestSeconds("10"));
        assertEquals(Validator.Error.OUT_OF_RANGE, ProgramEditor.checkRestSeconds("700"));
        assertEquals(Validator.Error.EMPTY, ProgramEditor.checkRestSeconds(""));
    }

    @Test
    public void lowerBoundOverride_nullWhenEmptyOrDefault() {
        assertNull(ProgramEditor.lowerBoundOverride("", TrainingStyle.VOLUME));
        assertNull(ProgramEditor.lowerBoundOverride("6", TrainingStyle.VOLUME));
        assertEquals(Integer.valueOf(8), ProgramEditor.lowerBoundOverride("8", TrainingStyle.VOLUME));
        assertEquals(Integer.valueOf(5), ProgramEditor.lowerBoundOverride(" 5 ", TrainingStyle.HEAVY));
    }
}
