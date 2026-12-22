package com.hamza.gymapp.logic.workout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hamza.gymapp.util.Validator;

import org.junit.Test;

/** Set girişi doğrulaması. */
public class SetInputTest {

    @Test
    public void validSet_acceptsDecimalComma() {
        SetInput input = SetInput.parse("62,5", "10", false);
        assertTrue(input.isValid());
        assertEquals(62.5, input.weightKg, 1e-9);
        assertEquals(10, input.reps);
    }

    @Test
    public void emptyWeight_isError_exceptBodyweight() {
        assertEquals(Validator.Error.EMPTY, SetInput.parse("", "10", false).weightError);
        SetInput bodyweight = SetInput.parse("", "12", true);
        assertTrue(bodyweight.isValid());
        assertEquals(0.0, bodyweight.weightKg, 1e-9);
    }

    @Test
    public void zeroWeight_onlyForBodyweight() {
        // Ağırlıklı harekette 0 kg geçmişi ve sonraki hedefi bozar
        assertEquals(Validator.Error.OUT_OF_RANGE, SetInput.parse("0", "12", false).weightError);
        assertTrue(SetInput.parse("0,5", "12", false).isValid());
        assertTrue(SetInput.parse("0", "12", true).isValid());
    }

    @Test
    public void outOfRange() {
        assertEquals(Validator.Error.OUT_OF_RANGE, SetInput.parse("501", "5", false).weightError);
        assertEquals(Validator.Error.OUT_OF_RANGE, SetInput.parse("50", "0", false).repsError);
        assertEquals(Validator.Error.OUT_OF_RANGE, SetInput.parse("50", "101", false).repsError);
        assertFalse(SetInput.parse("50", "", false).isValid());
    }

    @Test
    public void pastDate_futureIsRejected() {
        assertEquals(Validator.Error.EMPTY, Validator.checkPastDate(null, 100));
        assertEquals(Validator.Error.NONE, Validator.checkPastDate(100L, 100));
        assertEquals(Validator.Error.NONE, Validator.checkPastDate(90L, 100));
        assertEquals(Validator.Error.FUTURE_DATE, Validator.checkPastDate(101L, 100));
    }
}
