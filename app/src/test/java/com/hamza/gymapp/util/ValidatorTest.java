package com.hamza.gymapp.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Form doğrulama kurallarının testleri. */
public class ValidatorTest {

    @Test
    public void normalizeEmail_trimsAndLowercases() {
        assertEquals("ali@mail.com", Validator.normalizeEmail("  Ali@Mail.COM "));
    }

    @Test
    public void normalizeEmail_capitalI_becomesDottedI() {
        // Locale.ROOT sayesinde "I" → "i" (Türkçe kuralıyla "ı" olsaydı e-posta bozulurdu)
        assertEquals("isim@mail.com", Validator.normalizeEmail("ISIM@MAIL.COM"));
    }

    @Test
    public void checkEmail() {
        assertEquals(Validator.Error.NONE, Validator.checkEmail("ali@mail.com"));
        assertEquals(Validator.Error.EMPTY, Validator.checkEmail(""));
        assertEquals(Validator.Error.INVALID_EMAIL, Validator.checkEmail("ali@mail"));
        assertEquals(Validator.Error.INVALID_EMAIL, Validator.checkEmail("ali.mail.com"));
    }

    @Test
    public void checkNewPassword() {
        assertEquals(Validator.Error.EMPTY, Validator.checkNewPassword(""));
        assertEquals(Validator.Error.PASSWORD_TOO_SHORT, Validator.checkNewPassword("abc12"));
        assertEquals(Validator.Error.PASSWORD_NEEDS_LETTER_AND_DIGIT, Validator.checkNewPassword("abcdefgh"));
        assertEquals(Validator.Error.PASSWORD_NEEDS_LETTER_AND_DIGIT, Validator.checkNewPassword("12345678"));
        assertEquals(Validator.Error.NONE, Validator.checkNewPassword("şifre123"));
    }

    @Test
    public void checkPasswordConfirm() {
        assertEquals(Validator.Error.NONE, Validator.checkPasswordConfirm("abcd1234", "abcd1234"));
        assertEquals(Validator.Error.PASSWORDS_DONT_MATCH, Validator.checkPasswordConfirm("abcd1234", "abcd1235"));
        assertEquals(Validator.Error.EMPTY, Validator.checkPasswordConfirm("abcd1234", ""));
    }

    @Test
    public void parseDecimal_acceptsCommaAndDot() {
        assertEquals(72.5, Validator.parseDecimal("72,5"), 1e-9);
        assertEquals(72.5, Validator.parseDecimal(" 72.5 "), 1e-9);
        assertEquals(null, Validator.parseDecimal("abc"));
        assertEquals(null, Validator.parseDecimal(""));
    }

    @Test
    public void checkIntInRange() {
        assertEquals(Validator.Error.NONE, Validator.checkIntInRange("25", 13, 100));
        assertEquals(Validator.Error.EMPTY, Validator.checkIntInRange(" ", 13, 100));
        assertEquals(Validator.Error.NOT_A_NUMBER, Validator.checkIntInRange("2a", 13, 100));
        assertEquals(Validator.Error.OUT_OF_RANGE, Validator.checkIntInRange("12", 13, 100));
        assertEquals(Validator.Error.OUT_OF_RANGE, Validator.checkIntInRange("101", 13, 100));
    }

    @Test
    public void checkDecimalInRange() {
        assertEquals(Validator.Error.NONE, Validator.checkDecimalInRange("72,5", 30, 300));
        assertEquals(Validator.Error.OUT_OF_RANGE, Validator.checkDecimalInRange("29.9", 30, 300));
        assertEquals(Validator.Error.NOT_A_NUMBER, Validator.checkDecimalInRange("NaN", 30, 300));
    }

    @Test
    public void checkName() {
        assertEquals(Validator.Error.NONE, Validator.checkName("Deniz"));
        assertEquals(Validator.Error.EMPTY, Validator.checkName("   "));
        assertEquals(Validator.Error.NAME_LENGTH, Validator.checkName("H"));
    }
}
