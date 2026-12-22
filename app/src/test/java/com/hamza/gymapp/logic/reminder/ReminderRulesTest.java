package com.hamza.gymapp.logic.reminder;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Hatırlatıcı kuralları: tercih edilen gün, "X gündür antrenman yok", bir sonraki çalışma anı. */
public class ReminderRulesTest {

    /** Çarşamba */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Test
    public void trainingDay_onlyOnSelectedDays_andNotIfTrainedToday() {
        int monWed = ReminderRules.bitOf(DayOfWeek.MONDAY) | ReminderRules.bitOf(DayOfWeek.WEDNESDAY);
        assertEquals(5, monWed);
        assertEquals(ReminderRules.Kind.TRAINING_DAY,
                ReminderRules.daily(TODAY, monWed, 3, null, false, null, null).kind);
        assertEquals(ReminderRules.Kind.NONE,
                ReminderRules.daily(TODAY, monWed, 3, null, true, null, null).kind);
        // Bugün zaten hatırlatıldı: ikinci kez yok; dün hatırlatıldıysa bugün yine var
        assertEquals(ReminderRules.Kind.NONE,
                ReminderRules.daily(TODAY, monWed, 3, null, false, TODAY, null).kind);
        assertEquals(ReminderRules.Kind.TRAINING_DAY,
                ReminderRules.daily(TODAY, monWed, 3, null, false, TODAY.minusDays(2), null).kind);
        // Perşembe seçili değil; gün seçildiyse "antrenman yok" uyarısı kullanılmaz
        assertEquals(ReminderRules.Kind.NONE,
                ReminderRules.daily(TODAY.plusDays(1), monWed, 3, TODAY.minusDays(10), false, null, null).kind);
    }

    @Test
    public void inactivity_afterXDays_thenAtMostEveryXDays() {
        LocalDate last = TODAY.minusDays(3);
        ReminderRules.Decision d = ReminderRules.daily(TODAY, 0, 3, last, false, null, null);
        assertEquals(ReminderRules.Kind.INACTIVITY, d.kind);
        assertEquals(3, d.daysSince);
        // 2 gün: henüz değil; kapalı (0): hiç; hiç antrenman yok: hiç
        assertEquals(ReminderRules.Kind.NONE, ReminderRules.daily(TODAY, 0, 3, TODAY.minusDays(2), false, null, null).kind);
        assertEquals(ReminderRules.Kind.NONE, ReminderRules.daily(TODAY, 0, 0, last, false, null, null).kind);
        assertEquals(ReminderRules.Kind.NONE, ReminderRules.daily(TODAY, 0, 3, null, false, null, null).kind);
        // Bugün uyarıldı: yarın ve öbür gün tekrar yok, 3 gün sonra tekrar
        assertEquals(ReminderRules.Kind.NONE, ReminderRules.daily(TODAY.plusDays(1), 0, 3, last, false, null, TODAY).kind);
        assertEquals(ReminderRules.Kind.NONE, ReminderRules.daily(TODAY.plusDays(2), 0, 3, last, false, null, TODAY).kind);
        assertEquals(ReminderRules.Kind.INACTIVITY, ReminderRules.daily(TODAY.plusDays(3), 0, 3, last, false, null, TODAY).kind);
        // Eski uyarı son antrenmandan önceyse sayılmaz
        assertEquals(ReminderRules.Kind.INACTIVITY,
                ReminderRules.daily(TODAY, 0, 3, last, false, null, last.minusDays(1)).kind);
    }

    @Test
    public void nextRunTimes() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 9, 17, 30); // Çarşamba 17:30
        assertEquals(Duration.ofMinutes(30), ReminderRules.untilDaily(now, 18, 0));
        assertEquals(Duration.ofHours(23).plusMinutes(30), ReminderRules.untilDaily(now.plusHours(1), 18, 0));
        // Sonraki Pazartesi 09:00: 4 gün 15,5 saat sonra
        assertEquals(Duration.ofDays(4).plusHours(15).plusMinutes(30),
                ReminderRules.untilWeekly(now, DayOfWeek.MONDAY, 9, 0));
        // Tam Pazartesi 09:00'da: bir hafta sonrası
        assertEquals(Duration.ofDays(7),
                ReminderRules.untilWeekly(LocalDateTime.of(2026, 12, 14, 9, 0), DayOfWeek.MONDAY, 9, 0));
    }
}
