package com.hamza.gymapp.logic.nutrition;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.entity.Goal;

import java.util.List;

/**
 * Kilo eğilimi. Günlük tartı su ve yemek yüzünden 1–2 kg oynar; bu yüzden tek tartı yerine
 * 7 günlük ortalamalar kıyaslanır: son 7 gün (bugün dahil) ile ondan önceki 7 gün. Haftalık
 * değişim hedefin aralığı dışındaysa kalori değişikliği önerilir.
 */
public final class WeightTrend {

    /** Tek tartı: tarih (epoch günü) ve kilo */
    public static final class Point {
        public final long day;
        public final double kg;

        public Point(long day, double kg) {
            this.day = day;
            this.kg = kg;
        }
    }

    /** Öneri türü */
    public enum Advice {
        /** Kıyas için yeterli tartı yok */
        NOT_ENOUGH_DATA,
        /** Değişim hedef aralığında */
        ON_TRACK,
        /** Kilo hedefe göre yavaş artıyor / hızlı düşüyor: kalori artırılmalı */
        INCREASE,
        /** Kilo hedefe göre hızlı artıyor / yavaş düşüyor: kalori azaltılmalı */
        DECREASE
    }

    /** Son 7 günün ortalaması; bu pencerede tartı yoksa null */
    public final Double currentAverage;
    public final int currentCount;
    /** Önceki 7 günün ortalaması; tartı yoksa null */
    public final Double previousAverage;
    public final int previousCount;
    /** Haftalık değişim (% vücut ağırlığı); iki pencerede de yeterli tartı yoksa null */
    public final Double weeklyChangePercent;

    private WeightTrend(Double currentAverage, int currentCount, Double previousAverage, int previousCount) {
        this.currentAverage = currentAverage;
        this.currentCount = currentCount;
        this.previousAverage = previousAverage;
        this.previousCount = previousCount;
        boolean enough = currentCount >= Constants.TREND_MIN_ENTRIES
                && previousCount >= Constants.TREND_MIN_ENTRIES;
        this.weeklyChangePercent = enough
                ? (currentAverage - previousAverage) / previousAverage * 100 : null;
    }

    public static WeightTrend of(List<Point> points, long today) {
        double currentSum = 0;
        int currentCount = 0;
        double previousSum = 0;
        int previousCount = 0;
        for (Point p : points) {
            long age = today - p.day;
            if (age >= 0 && age < 7) {
                currentSum += p.kg;
                currentCount++;
            } else if (age >= 7 && age < 14) {
                previousSum += p.kg;
                previousCount++;
            }
        }
        return new WeightTrend(currentCount > 0 ? currentSum / currentCount : null, currentCount,
                previousCount > 0 ? previousSum / previousCount : null, previousCount);
    }

    /**
     * Grafik için haftalık ortalama kilo: firstWeekStart gününden başlayan her 7 günlük dilimin
     * ortalaması; tartı olmayan haftada null.
     */
    public static Double[] weeklyAverages(List<Point> points, long firstWeekStart, int weeks) {
        double[] sums = new double[weeks];
        int[] counts = new int[weeks];
        for (Point p : points) {
            long offset = p.day - firstWeekStart;
            if (offset < 0) continue;
            int week = (int) (offset / 7);
            if (week >= weeks) continue;
            sums[week] += p.kg;
            counts[week]++;
        }
        Double[] result = new Double[weeks];
        for (int i = 0; i < weeks; i++) result[i] = counts[i] > 0 ? sums[i] / counts[i] : null;
        return result;
    }

    /** Hedefin haftalık değişim aralığı (% vücut ağırlığı): {alt, üst} */
    public static double[] targetRange(Goal goal) {
        switch (goal) {
            case BULK:
                return new double[]{0.25, 0.5};
            case CUT:
                return new double[]{-1.0, -0.5};
            default:
                return new double[]{-0.25, 0.25};
        }
    }

    /** Hedefe göre öneri */
    public Advice advice(Goal goal) {
        if (weeklyChangePercent == null) return Advice.NOT_ENOUGH_DATA;
        double[] range = targetRange(goal);
        if (weeklyChangePercent < range[0]) return Advice.INCREASE;
        if (weeklyChangePercent > range[1]) return Advice.DECREASE;
        return Advice.ON_TRACK;
    }
}
