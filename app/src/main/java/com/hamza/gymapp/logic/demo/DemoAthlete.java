package com.hamza.gymapp.logic.demo;

import com.hamza.gymapp.logic.program.KnownLift;
import com.hamza.gymapp.logic.program.StartWeightCalculator;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Örnek veri için sanal sporcu (orta seviye, ~78 kg). Her hareketin tahmini 1RM'i haftadan
 * haftaya biraz artar; verilen ağırlıkta kaç tekrar yapılacağı Epley formülünün tersiyle bulunur,
 * setler arası yorgunluk ve küçük rastgelelik eklenir. Sabit tohumla her seferinde aynı veri çıkar.
 */
public final class DemoAthlete {

    /** Haftalık güç artışı (tahmini 1RM'e oransal) */
    static final double WEEKLY_GAIN = 0.012;
    /** Vücut ağırlığı hareketlerinde haftalık tekrar artışı */
    static final double WEEKLY_REP_GAIN = 0.4;
    /** Kötü günde (uykusuzluk, yorgunluk) her sette eksik kalan tekrar */
    static final int BAD_DAY_PENALTY = 2;
    static final int MAX_REPS = 20;

    /** Hareket anahtarı → başlangıçtaki tahmini 1RM (kg; dambıl hareketlerinde tek dambıl) */
    private static final Map<String, Double> ONE_REP_MAX = new HashMap<>();
    /** Vücut ağırlığı hareketi → başlangıçta ilk setteki tekrar */
    private static final Map<String, Integer> BODYWEIGHT_REPS = new HashMap<>();

    static {
        // Ana bileşikler: bilinen kaldırışlarla tutarlı (ör. bench 80 × 6 → Epley 96)
        ONE_REP_MAX.put("squat", 120.0);
        ONE_REP_MAX.put("bench_press", 96.0);
        ONE_REP_MAX.put("deadlift", 152.0);
        ONE_REP_MAX.put("overhead_press", 60.0);
        ONE_REP_MAX.put("barbell_row", 88.0);
        ONE_REP_MAX.put("romanian_deadlift", 115.0);
        ONE_REP_MAX.put("leg_press", 230.0);
        ONE_REP_MAX.put("lat_pulldown", 85.0);
        ONE_REP_MAX.put("seated_cable_row", 85.0);
        ONE_REP_MAX.put("incline_dumbbell_press", 34.0);
        ONE_REP_MAX.put("dumbbell_shoulder_press", 28.0);
        ONE_REP_MAX.put("lateral_raise", 13.0);
        ONE_REP_MAX.put("biceps_curl", 42.0);
        ONE_REP_MAX.put("leg_curl", 62.0);
        ONE_REP_MAX.put("leg_extension", 75.0);
        ONE_REP_MAX.put("calf_raise", 125.0);
        ONE_REP_MAX.put("bulgarian_split_squat", 34.0);
        BODYWEIGHT_REPS.put("pull_up", 8);
        BODYWEIGHT_REPS.put("dips", 12);
        BODYWEIGHT_REPS.put("hanging_leg_raise", 10);
    }

    private final Random random;

    public DemoAthlete(long seed) {
        this.random = new Random(seed);
    }

    /** Bilinen kaldırışlar ekranına girilecek setler (ana bileşikler); başlangıç ağırlıkları bunlardan hesaplanır. */
    public static Map<String, KnownLift> knownLifts() {
        Map<String, KnownLift> lifts = new LinkedHashMap<>();
        lifts.put("squat", new KnownLift(100, 6));
        lifts.put("bench_press", new KnownLift(80, 6));
        lifts.put("deadlift", new KnownLift(130, 5));
        lifts.put("overhead_press", new KnownLift(50, 6));
        lifts.put("barbell_row", new KnownLift(70, 8));
        return Collections.unmodifiableMap(lifts);
    }

    /** Hareketin verilen haftadaki tahmini 1RM'i; tanımsız harekette 0. */
    public static double oneRepMax(String key, int week) {
        Double base = ONE_REP_MAX.get(key);
        return base == null ? 0 : base * (1 + WEEKLY_GAIN * week);
    }

    /**
     * Ağırlığı henüz bilinmeyen (ilk kez yapılan) hareket için seçilen ağırlık: üst eşik tekrarına
     * göre çalışma ağırlığının %90'ı, artış adımına aşağı yuvarlanır (başlangıç ağırlığıyla aynı kural).
     */
    public static double firstWeight(double oneRepMax, int upperThreshold, double incrementKg) {
        double raw = StartWeightCalculator.workingWeight(oneRepMax, upperThreshold) * StartWeightCalculator.START_FACTOR;
        return Math.max(incrementKg, Math.floor(raw / incrementKg) * incrementKg);
    }

    /**
     * Ağırlıklı harekette setIndex. (0'dan) sette yapılan tekrar. İlk set Epley'in tersi:
     * 30 × (1RM / ağırlık − 1); sonraki her set 1 tekrar az; kötü günde 2 tekrar az; −1/0/+1
     * rastgelelik. Üst eşiği en fazla 1 geçer (çift ilerlemede üst eşiğe ulaşınca durulur); en az 1.
     */
    public int reps(double oneRepMax, double weightKg, int upperThreshold, int setIndex, boolean badDay) {
        int possible = (int) Math.floor(30 * (oneRepMax / weightKg - 1));
        int reps = possible - setIndex - (badDay ? BAD_DAY_PENALTY : 0) + random.nextInt(3) - 1;
        return clamp(reps, upperThreshold);
    }

    /** Vücut ağırlığı hareketinde setIndex. sette yapılan tekrar (haftalık artış, yorgunluk, rastgelelik). */
    public int bodyweightReps(String key, int week, int upperThreshold, int setIndex, boolean badDay) {
        Integer base = BODYWEIGHT_REPS.get(key);
        double start = base == null ? 8 : base;
        int reps = (int) Math.floor(start + WEEKLY_REP_GAIN * week) - setIndex
                - (badDay ? BAD_DAY_PENALTY : 0) + random.nextInt(3) - 1;
        return clamp(reps, upperThreshold);
    }

    private int clamp(int reps, int upperThreshold) {
        int max = Math.min(MAX_REPS, upperThreshold + random.nextInt(2));
        return Math.max(1, Math.min(reps, max));
    }
}
