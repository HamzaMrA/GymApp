package com.hamza.gymapp.logic.steps;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adım sensörü (TYPE_STEP_COUNTER) telefon açıldığından beri atılan toplam adımı verir; sadece
 * uygulama açıkken okunur. İki okuma arasındaki fark günlere bölünür: aradaki süre birden çok güne
 * yayılıyorsa adımlar her güne düşen süre oranında paylaştırılır (kesin değil, yaklaşık). Sayaç
 * küçülmüşse telefon yeniden başlamıştır: yeni değerin tamamı açılıştan beri atılan adımdır.
 */
public final class StepSplit {

    private StepSplit() {
    }

    /**
     * @param lastCounter  önceki okumadaki sayaç
     * @param lastTimeMs   önceki okumanın zamanı
     * @param counter      yeni sayaç
     * @param nowMs        yeni okumanın zamanı
     * @param bootTimeMs   telefonun açıldığı an (yeniden başlatmada aralığın başı)
     * @return gün (epoch günü) → o güne eklenecek adım; fark yoksa boş
     */
    public static Map<Long, Integer> split(long lastCounter, long lastTimeMs, long counter, long nowMs,
                                           long bootTimeMs, ZoneId zone) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        long steps;
        long startMs;
        if (counter >= lastCounter) {
            steps = counter - lastCounter;
            startMs = lastTimeMs;
        } else {
            steps = counter;
            startMs = Math.max(lastTimeMs, bootTimeMs);
        }
        if (steps <= 0) return result;
        long endMs = Math.max(nowMs, startMs);
        long totalMs = endMs - startMs;
        LocalDate startDay = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate();
        LocalDate endDay = Instant.ofEpochMilli(endMs).atZone(zone).toLocalDate();
        if (totalMs == 0 || startDay.equals(endDay)) {
            result.put(endDay.toEpochDay(), (int) steps);
            return result;
        }
        // Her günün aralıkta kalan süresi; yuvarlama artığı son güne eklenir
        long assigned = 0;
        for (LocalDate day = startDay; !day.isAfter(endDay); day = day.plusDays(1)) {
            long dayStart = Math.max(startMs, startOfDay(day, zone));
            long dayEnd = Math.min(endMs, startOfDay(day.plusDays(1), zone));
            long share;
            if (day.equals(endDay)) {
                share = steps - assigned;
            } else {
                share = Math.round((double) steps * (dayEnd - dayStart) / totalMs);
                assigned += share;
            }
            if (share > 0) result.put(day.toEpochDay(), (int) share);
        }
        return result;
    }

    private static long startOfDay(LocalDate day, ZoneId zone) {
        ZonedDateTime start = day.atStartOfDay(zone);
        return start.toInstant().toEpochMilli();
    }
}
