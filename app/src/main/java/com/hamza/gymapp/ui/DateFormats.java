package com.hamza.gymapp.ui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Tarih ve saat metinleri. Arayüz Türkçe olduğu için ay/gün adları telefonun dilinden bağımsız
 * Türkçe yazılır. Antrenman tarihleri gün numarası olarak saklanır (LocalDate.toEpochDay).
 */
public final class DateFormats {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TURKISH);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM", TURKISH);
    private static final DateTimeFormatter SHORT_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", TURKISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", TURKISH);

    private DateFormats() {
    }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }

    /** "30 Kasım 2026, Pazartesi" */
    public static String full(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(FULL);
    }

    /** "28 Kas" */
    public static String shortDate(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(SHORT);
    }

    /** Pazartesi'den başlayan haftanın aralığı: "7–13 Ara 2026", "30 Kas – 6 Ara 2026" */
    public static String weekRange(LocalDate start) {
        LocalDate end = start.plusDays(6);
        if (start.getMonth() == end.getMonth()) return start.getDayOfMonth() + "–" + end.format(SHORT_YEAR);
        if (start.getYear() == end.getYear()) return start.format(SHORT) + " – " + end.format(SHORT_YEAR);
        return start.format(SHORT_YEAR) + " – " + end.format(SHORT_YEAR);
    }

    /** "18:05" (telefonun saat diliminde) */
    public static String time(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(TIME);
    }
}
