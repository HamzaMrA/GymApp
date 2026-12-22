package com.hamza.gymapp.logic.reminder;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

/**
 * Hatırlatıcı kuralları. Günlük kontrol, kullanıcının seçtiği saatte bir kez yapılır:
 * tercih edilen gün seçtiyse o günlerde (o gün antrenman yoksa) hatırlatılır; gün seçmediyse
 * son antrenmandan bu yana X gün geçince "X gündür antrenman yok" denir ve en fazla X günde bir
 * tekrarlanır.
 */
public final class ReminderRules {

    private ReminderRules() {
    }

    public enum Kind {
        NONE,
        /** Bugün tercih edilen antrenman günü */
        TRAINING_DAY,
        /** Uzun süredir antrenman yok */
        INACTIVITY
    }

    public static final class Decision {
        public final Kind kind;
        /** INACTIVITY için son antrenmandan bu yana geçen gün */
        public final int daysSince;

        Decision(Kind kind, int daysSince) {
            this.kind = kind;
            this.daysSince = daysSince;
        }
    }

    /** Gün maskesi: Pazartesi 1, Salı 2, Çarşamba 4 ... Pazar 64 */
    public static int bitOf(DayOfWeek day) {
        return 1 << (day.getValue() - 1);
    }

    public static boolean isSelected(int mask, DayOfWeek day) {
        return (mask & bitOf(day)) != 0;
    }

    /**
     * @param mask             tercih edilen günler (0 = seçilmedi)
     * @param inactivityDays   "X gündür antrenman yok" eşiği (0 = kapalı)
     * @param lastWorkout      son tamamlanan antrenmanın günü; hiç yoksa null
     * @param trainedToday     bugün başlatılmış veya bitmiş antrenman var mı
     * @param lastTrainingNotice   son "antrenman günü" bildiriminin günü; yoksa null
     * @param lastInactivityNotice son "antrenman yok" bildiriminin günü; yoksa null
     */
    public static Decision daily(LocalDate today, int mask, int inactivityDays, LocalDate lastWorkout,
                                 boolean trainedToday, LocalDate lastTrainingNotice,
                                 LocalDate lastInactivityNotice) {
        if (mask != 0) {
            // Saat gün içinde ileri alınıp iş yeniden kurulursa aynı gün ikinci bildirim gitmez
            boolean remind = isSelected(mask, today.getDayOfWeek()) && !trainedToday
                    && !today.equals(lastTrainingNotice);
            return new Decision(remind ? Kind.TRAINING_DAY : Kind.NONE, 0);
        }
        if (inactivityDays <= 0 || lastWorkout == null || trainedToday) return new Decision(Kind.NONE, 0);
        int daysSince = (int) ChronoUnit.DAYS.between(lastWorkout, today);
        if (daysSince < inactivityDays) return new Decision(Kind.NONE, 0);
        // Son antrenmandan sonra ilk uyarı; sonra en fazla X günde bir
        boolean noticedSince = lastInactivityNotice != null && lastInactivityNotice.isAfter(lastWorkout);
        if (noticedSince && ChronoUnit.DAYS.between(lastInactivityNotice, today) < inactivityDays) {
            return new Decision(Kind.NONE, 0);
        }
        return new Decision(Kind.INACTIVITY, daysSince);
    }

    /** Bir sonraki "her gün hh:mm" anına kalan süre (saat geçtiyse yarın) */
    public static Duration untilDaily(LocalDateTime now, int hour, int minute) {
        LocalDateTime next = now.toLocalDate().atTime(hour, minute);
        if (!next.isAfter(now)) next = next.plusDays(1);
        return Duration.between(now, next);
    }

    /** Bir sonraki "her hafta gün hh:mm" anına kalan süre */
    public static Duration untilWeekly(LocalDateTime now, DayOfWeek day, int hour, int minute) {
        LocalDateTime next = now.toLocalDate().with(TemporalAdjusters.nextOrSame(day)).atTime(hour, minute);
        if (!next.isAfter(now)) next = next.plusWeeks(1);
        return Duration.between(now, next);
    }
}
