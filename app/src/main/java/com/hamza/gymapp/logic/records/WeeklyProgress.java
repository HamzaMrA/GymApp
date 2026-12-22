package com.hamza.gymapp.logic.records;

import com.hamza.gymapp.Constants;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Bir hareketin haftalık gelişimi (grafik için). Hafta Pazartesi başlar. Ağırlıklı harekette
 * haftanın en yüksek tahmini 1RM'i (Epley; çok yüksek tekrarlı setler sayılmaz), vücut ağırlığı
 * hareketinde haftanın en çok tekrarı. O hafta kayıt yoksa değer boştur; ara değer uydurulmaz.
 */
public final class WeeklyProgress {

    private WeeklyProgress() {
    }

    /** Tarihin haftasının Pazartesi'si */
    public static LocalDate weekStart(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    /** Serinin ilk haftası: bu hafta dahil geriye doğru `weeks` hafta */
    public static LocalDate firstWeek(LocalDate today, int weeks) {
        return weekStart(today).minusWeeks(weeks - 1L);
    }

    /**
     * @param weeks bu hafta dahil kaç hafta
     * @return uzunluğu `weeks` olan dizi, en eski hafta başta; kayıt olmayan hafta null
     */
    public static Double[] weeklyBest(List<Records.Entry> entries, boolean bodyweight, LocalDate today, int weeks) {
        Double[] values = new Double[weeks];
        LocalDate first = firstWeek(today, weeks);
        for (Records.Entry e : entries) {
            long index = ChronoUnit.WEEKS.between(first, weekStart(LocalDate.ofEpochDay(e.epochDay)));
            if (index < 0 || index >= weeks) continue;
            Double value = valueOf(e, bodyweight);
            if (value == null) continue;
            int i = (int) index;
            if (values[i] == null || value > values[i]) values[i] = value;
        }
        return values;
    }

    /** Kayıtlı (boş olmayan) hafta sayısı */
    public static int countWeeks(Double[] values) {
        int count = 0;
        for (Double v : values) {
            if (v != null) count++;
        }
        return count;
    }

    private static Double valueOf(Records.Entry e, boolean bodyweight) {
        if (bodyweight) return (double) e.reps;
        if (e.weightKg <= 0 || e.reps > Constants.RECORD_MAX_REPS) return null;
        return e.oneRepMax();
    }
}
