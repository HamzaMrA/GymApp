package com.hamza.gymapp.util;

import com.hamza.gymapp.Constants;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Form doğrulama kuralları. Android'e bağımlı değildir, birim testleri vardır.
 * Sonuç bir hata kodudur; ekrandaki Türkçe mesajı arayüz katmanı seçer.
 */
public final class Validator {

    /** Doğrulama sonucu: NONE = sorun yok */
    public enum Error {
        NONE,
        EMPTY,
        INVALID_EMAIL,
        PASSWORD_TOO_SHORT,
        PASSWORD_NEEDS_LETTER_AND_DIGIT,
        PASSWORDS_DONT_MATCH,
        NAME_LENGTH,
        NOT_A_NUMBER,
        OUT_OF_RANGE,
        FUTURE_DATE
    }

    /** Basit e-posta kalıbı: ad@alan.uzantı */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validator() {
    }

    /**
     * E-postayı karşılaştırılabilir hâle getirir: boşlukları atar, küçük harfe çevirir.
     * Locale.ROOT kullanılır; Türkçe yerel ayarda "I" harfi "ı" olur.
     */
    public static String normalizeEmail(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public static Error checkEmail(String email) {
        if (email == null || email.isEmpty()) return Error.EMPTY;
        if (!EMAIL_PATTERN.matcher(email).matches()) return Error.INVALID_EMAIL;
        return Error.NONE;
    }

    /** Kayıtta şifre kuralı: en az 8 karakter, en az bir harf ve bir rakam. */
    public static Error checkNewPassword(String password) {
        if (password == null || password.isEmpty()) return Error.EMPTY;
        if (password.length() < Constants.PASSWORD_MIN_LENGTH) return Error.PASSWORD_TOO_SHORT;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        if (!hasLetter || !hasDigit) return Error.PASSWORD_NEEDS_LETTER_AND_DIGIT;
        return Error.NONE;
    }

    /** Girişte şifrenin sadece boş olmadığına bakılır (kural kayıtta uygulanır). */
    public static Error checkLoginPassword(String password) {
        return (password == null || password.isEmpty()) ? Error.EMPTY : Error.NONE;
    }

    public static Error checkPasswordConfirm(String password, String confirm) {
        if (confirm == null || confirm.isEmpty()) return Error.EMPTY;
        return confirm.equals(password) ? Error.NONE : Error.PASSWORDS_DONT_MATCH;
    }

    public static Error checkName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) return Error.EMPTY;
        if (trimmed.length() < Constants.NAME_MIN_LENGTH || trimmed.length() > Constants.NAME_MAX_LENGTH) {
            return Error.NAME_LENGTH;
        }
        return Error.NONE;
    }

    /**
     * Ondalık sayı okur; Türkçe klavyedeki virgülü de kabul eder ("72,5" → 72.5).
     * Okunamazsa null döner.
     */
    public static Double parseDecimal(String raw) {
        if (raw == null) return null;
        String s = raw.trim().replace(',', '.');
        if (s.isEmpty()) return null;
        try {
            double value = Double.parseDouble(s);
            return (Double.isNaN(value) || Double.isInfinite(value)) ? null : value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Tam sayı alanı: boş mu, sayı mı, [min, max] aralığında mı? */
    public static Error checkIntInRange(String raw, int min, int max) {
        if (raw == null || raw.trim().isEmpty()) return Error.EMPTY;
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return Error.NOT_A_NUMBER;
        }
        return (value < min || value > max) ? Error.OUT_OF_RANGE : Error.NONE;
    }

    /** Ondalık sayı alanı: boş mu, sayı mı, [min, max] aralığında mı? */
    public static Error checkDecimalInRange(String raw, double min, double max) {
        if (raw == null || raw.trim().isEmpty()) return Error.EMPTY;
        Double value = parseDecimal(raw);
        if (value == null) return Error.NOT_A_NUMBER;
        return (value < min || value > max) ? Error.OUT_OF_RANGE : Error.NONE;
    }

    /**
     * Geçmiş antrenman tarihi: seçilmiş mi, gelecekte mi? Tarihler gün numarasıdır
     * (LocalDate.toEpochDay); bugün kabul edilir.
     */
    public static Error checkPastDate(Long epochDay, long todayEpochDay) {
        if (epochDay == null) return Error.EMPTY;
        return epochDay > todayEpochDay ? Error.FUTURE_DATE : Error.NONE;
    }
}
