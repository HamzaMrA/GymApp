package com.hamza.gymapp.logic.demo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Örnek verinin kilo, ölçü ve adım geçmişi (DemoSchedule ile aynı 8 hafta + bu hafta).
 * Kilo haftada 3 kez tartılır, günlük ±0,4 kg dalgalanır ve yavaşça düşer; son hafta düşüş
 * hızlanır (kilo almadan kas hedefinde kalori artırma önerisi görünsün diye). Bel ölçüsü iki haftada
 * bir alınır ve azalır, kol ve göğüs az artar. Adımlar her gün 5.000–12.000 arasıdır.
 */
public final class DemoBody {

    /** Tartı günleri: Pazartesi, Çarşamba, Cumartesi */
    private static final DayOfWeek[] WEIGH_DAYS = {DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY};
    static final double START_WEIGHT = 78.9;
    /** Haftalık kilo değişimi (kg) ve son haftanın ek düşüşü */
    static final double WEEKLY_CHANGE = -0.08;
    static final double LAST_WEEK_EXTRA = -0.4;

    private DemoBody() {
    }

    /** Bir günün kaydı; ölçü alınmayan alanlar null */
    public static final class Entry {
        public final LocalDate date;
        public final double weightKg;
        public final Double waistCm;
        public final Double chestCm;
        public final Double armCm;

        Entry(LocalDate date, double weightKg, Double waistCm, Double chestCm, Double armCm) {
            this.date = date;
            this.weightKg = weightKg;
            this.waistCm = waistCm;
            this.chestCm = chestCm;
            this.armCm = armCm;
        }
    }

    /** Bugün dahil, tarih sırasıyla kilo/ölçü kayıtları */
    public static List<Entry> entries(LocalDate today, long seed) {
        Random random = new Random(seed);
        LocalDate first = today.with(DayOfWeek.MONDAY).minusWeeks(DemoSchedule.WEEKS);
        LocalDate lastWeekStart = today.minusDays(6);
        List<Entry> list = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
            if (!isWeighDay(day)) continue;
            double weeks = (day.toEpochDay() - first.toEpochDay()) / 7.0;
            double trend = START_WEIGHT + WEEKLY_CHANGE * weeks;
            if (!day.isBefore(lastWeekStart)) trend += LAST_WEEK_EXTRA;
            double weight = round(trend + (random.nextDouble() - 0.5) * 0.8, 10);
            Double waist = null;
            Double chest = null;
            Double arm = null;
            // Ölçüler iki haftada bir Pazartesi
            int week = (int) weeks;
            if (day.getDayOfWeek() == DayOfWeek.MONDAY && week % 2 == 0) {
                waist = round(85.0 - 0.3 * week, 2);
                chest = round(100.0 + 0.15 * week, 2);
                arm = round(35.5 + 0.1 * week, 2);
            }
            list.add(new Entry(day, weight, waist, chest, arm));
        }
        return list;
    }

    /** Gün → adım; bugün yarım gün sayılır */
    public static Map<LocalDate, Integer> steps(LocalDate today, long seed) {
        Random random = new Random(seed + 1);
        LocalDate first = today.with(DayOfWeek.MONDAY).minusWeeks(DemoSchedule.WEEKS);
        Map<LocalDate, Integer> map = new LinkedHashMap<>();
        for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
            int steps = 5_000 + random.nextInt(7_000);
            if (day.equals(today)) steps /= 2;
            map.put(day, steps);
        }
        return map;
    }

    private static boolean isWeighDay(LocalDate day) {
        for (DayOfWeek d : WEIGH_DAYS) if (day.getDayOfWeek() == d) return true;
        return false;
    }

    /** Ondalık yuvarlama: factor 10 → 0,1; factor 2 → 0,5 */
    private static double round(double value, int factor) {
        return Math.round(value * factor) / (double) factor;
    }
}
