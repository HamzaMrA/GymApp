package com.hamza.gymapp.logic.workout;

import java.util.ArrayList;
import java.util.List;

/**
 * Antrenman başlarken setlerin hazır değerleri (kullanıcı çoğu zaman sadece onaylar).
 * Ağırlık: hedef ağırlık (kalibrasyonda 0 = boş).
 * Tekrar: ağırlık geçen seansla aynıysa geçen seansın aynı sıradaki seti (onu geçmek hedeflenir);
 * ağırlık değiştiyse, geçmiş yoksa veya o sırada set yoksa üst eşik.
 */
public final class SetPrefill {

    /** Plan dışı harekette, geçmiş yoksa açılan set sayısı */
    public static final int DEFAULT_FREE_SETS = 3;

    private static final double EPSILON = 1e-9;

    private SetPrefill() {
    }

    /**
     * @param setCount       açılacak set sayısı
     * @param targetWeightKg hedef ağırlık; kalibrasyonda null
     * @param upperThreshold üst eşik
     * @param last           aynı hareketin son seansı; yoksa null
     */
    public static List<SetRecord> prefill(int setCount, Double targetWeightKg, int upperThreshold,
                                          SessionRecord last) {
        double weight = targetWeightKg != null ? targetWeightKg : 0;
        boolean sameWeight = last != null && targetWeightKg != null
                && Math.abs(last.referenceWeight() - targetWeightKg) < EPSILON;
        List<SetRecord> sets = new ArrayList<>(setCount);
        for (int i = 0; i < setCount; i++) {
            int reps = sameWeight && i < last.sets.size() ? last.sets.get(i).reps : upperThreshold;
            sets.add(new SetRecord(weight, reps));
        }
        return sets;
    }

    /** Plan dışı hareketin set sayısı: geçen seanstaki kadar, geçmiş yoksa varsayılan. */
    public static int freeSetCount(SessionRecord last) {
        return last != null ? last.sets.size() : DEFAULT_FREE_SETS;
    }
}
