package com.hamza.gymapp.logic.workout;

import com.hamza.gymapp.data.entity.TrainingStyle;

import java.util.Locale;

/**
 * Dinlenme sayacının durumu (değişmez nesne). Sayaç her zaman ileri sayar (kronometre); hareketin
 * bir dinlenme hedefi varsa hedef dolunca uyarı verilir ama sayaç durmaz. Zamanlar epoch ms.
 */
public final class RestTimer {

    /** Hangi antrenmanın sayacı */
    public final long workoutId;
    public final long startedAt;
    /** Durdurulduğu an; çalışıyorsa null */
    public final Long stoppedAt;
    /** Dinlenme hedefi (sn); hedef yoksa null */
    public final Integer targetSeconds;
    /** Az önce yapılan hareket (bildirim başlığı) */
    public final String exerciseName;
    /** Sıradaki set, ör. "Bench Press, 2. set"; yoksa null */
    public final String nextSet;

    public RestTimer(long workoutId, long startedAt, Long stoppedAt, Integer targetSeconds,
                     String exerciseName, String nextSet) {
        this.workoutId = workoutId;
        this.startedAt = startedAt;
        this.stoppedAt = stoppedAt;
        this.targetSeconds = targetSeconds;
        this.exerciseName = exerciseName;
        this.nextSet = nextSet;
    }

    public boolean isRunning() {
        return stoppedAt == null;
    }

    /** Aynı sayacın durdurulmuş hâli */
    public RestTimer stop(long now) {
        return new RestTimer(workoutId, startedAt, now, targetSeconds, exerciseName, nextSet);
    }

    /** Geçen süre (sn): çalışıyorsa şimdiye kadar, durdurulduysa durdurulana kadar. */
    public long elapsedSeconds(long now) {
        long end = stoppedAt != null ? stoppedAt : now;
        return Math.max(0, (end - startedAt) / 1000);
    }

    /** Hedef doldu mu (hedef yoksa hiçbir zaman) */
    public boolean isOverTarget(long now) {
        return targetSeconds != null && elapsedSeconds(now) >= targetSeconds;
    }

    /** Hedefin dolacağı an (alarm zamanı); hedef yoksa null */
    public Long targetAt() {
        return targetSeconds != null ? startedAt + targetSeconds * 1000L : null;
    }

    /**
     * Hareketin dinlenme hedefi (sn). Hareket ayarı: null = stilin varsayılanı, 0 = hedef yok,
     * pozitif = özel süre. Kullanıcı hedef uyarılarını kapattıysa hedef yoktur (sadece kronometre).
     *
     * @return hedef saniye; hedef yoksa null
     */
    public static Integer targetSeconds(Integer restSecondsOverride, TrainingStyle style,
                                        boolean warningsEnabled) {
        if (!warningsEnabled) return null;
        if (restSecondsOverride == null) return style.defaultRestSeconds;
        return restSecondsOverride > 0 ? restSecondsOverride : null;
    }

    /** Saniyeyi "1:05" biçimine çevirir. */
    public static String clock(long seconds) {
        long s = Math.max(0, seconds);
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
