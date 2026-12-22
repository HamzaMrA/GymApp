package com.hamza.gymapp.logic.demo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Örnek verinin antrenman takvimi: bu haftanın Pazartesi'sinden WEEKS hafta öncesinden bugüne
 * (bugün hariç) Pazartesi, Salı, Perşembe, Cuma planlı antrenman. Gerçekçi olsun diye iki gün
 * atlanır, iki hafta sonu serbest antrenman yapılır ve iki gün "kötü gün"dür.
 */
public final class DemoSchedule {

    /** Kaç hafta geriye gidilir (içinde bulunulan hafta ayrıca, bugüne kadar) */
    public static final int WEEKS = 8;

    /** Haftanın planlı günleri (Pazartesi = 0) */
    static final int[] PLANNED_DAYS = {0, 1, 3, 4};
    /** {hafta, gün}: atlanan planlı günler */
    static final int[][] SKIPPED = {{3, 4}, {6, 3}};
    /** {hafta, gün}: serbest antrenman */
    static final int[][] FREE = {{2, 5}, {5, 6}};
    /** {hafta, gün}: tekrarların düşük olduğu günler */
    static final int[][] BAD_DAYS = {{4, 1}, {7, 0}};

    private DemoSchedule() {
    }

    /** Bir antrenman günü */
    public static final class Session {
        public final LocalDate date;
        /** 0'dan başlayan hafta sırası (ilerleme bu sayıyla artar) */
        public final int week;
        /** Serbest antrenman mı (programın sırasını ilerletmez) */
        public final boolean free;
        public final boolean badDay;

        Session(LocalDate date, int week, boolean free, boolean badDay) {
            this.date = date;
            this.week = week;
            this.free = free;
            this.badDay = badDay;
        }
    }

    /** Bugünden önceki antrenman günleri, tarih sırasıyla. */
    public static List<Session> sessions(LocalDate today) {
        LocalDate firstMonday = today.with(DayOfWeek.MONDAY).minusWeeks(WEEKS);
        List<Session> sessions = new ArrayList<>();
        for (int week = 0; week <= WEEKS; week++) {
            for (int day = 0; day < 7; day++) {
                LocalDate date = firstMonday.plusWeeks(week).plusDays(day);
                if (!date.isBefore(today)) return sessions;
                boolean planned = contains(PLANNED_DAYS, day) && !contains(SKIPPED, week, day);
                boolean free = contains(FREE, week, day);
                if (planned || free) {
                    sessions.add(new Session(date, week, free, contains(BAD_DAYS, week, day)));
                }
            }
        }
        return sessions;
    }

    private static boolean contains(int[] days, int day) {
        for (int d : days) {
            if (d == day) return true;
        }
        return false;
    }

    private static boolean contains(int[][] pairs, int week, int day) {
        for (int[] pair : pairs) {
            if (pair[0] == week && pair[1] == day) return true;
        }
        return false;
    }
}
