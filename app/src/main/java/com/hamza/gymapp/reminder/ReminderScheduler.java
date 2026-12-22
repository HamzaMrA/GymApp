package com.hamza.gymapp.reminder;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.logic.reminder.ReminderRules;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * Hatırlatıcı işlerini WorkManager'a kurar. Her iş tek seferliktir ve çalışınca bir sonrakini kurar
 * (günlük: seçilen saat, haftalık: Pazartesi 09:00). İşler uygulama kapalıyken ve telefon yeniden
 * başladıktan sonra da çalışır; pil tasarrufu nedeniyle birkaç dakika kayabilir.
 */
public final class ReminderScheduler {

    static final String WORK_DAILY = "daily_reminder";
    static final String WORK_WEEKLY = "weekly_report_notice";
    public static final DayOfWeek WEEKLY_DAY = DayOfWeek.MONDAY;
    public static final int WEEKLY_HOUR = 9;

    private ReminderScheduler() {
    }

    /**
     * Uygulama açılınca: kurulu iş yoksa kurar, varsa dokunmaz. Günlük ayarlar veritabanında
     * olduğundan burada okunmaz; ayar kapalıysa iş çalışınca bunu görür ve yeniden kurulmaz.
     */
    public static void ensureScheduled(Context context) {
        scheduleDaily(context, ExistingWorkPolicy.KEEP);
        long userId = new SessionManager(context).getUserId();
        if (new UserSettings(context, userId).isWeeklyReportEnabled()) {
            scheduleWeekly(context, ExistingWorkPolicy.KEEP);
        }
    }

    /** Saat veya günler değişince günlük işi yeniden kurar */
    public static void rescheduleDaily(Context context) {
        scheduleDaily(context, ExistingWorkPolicy.REPLACE);
    }

    public static void rescheduleWeekly(Context context) {
        scheduleWeekly(context, ExistingWorkPolicy.REPLACE);
    }

    public static void cancelDaily(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_DAILY);
    }

    public static void cancelWeekly(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_WEEKLY);
    }

    /** Çıkış yapılınca: hiçbir hatırlatıcı çalışmaz */
    public static void cancelAll(Context context) {
        cancelDaily(context);
        cancelWeekly(context);
    }

    /** Çalışan iş bir sonrakini kurar: çalışan işi iptal etmeden arkasına eklenir */
    static void scheduleNextDaily(Context context) {
        scheduleDaily(context, ExistingWorkPolicy.APPEND_OR_REPLACE);
    }

    static void scheduleNextWeekly(Context context) {
        scheduleWeekly(context, ExistingWorkPolicy.APPEND_OR_REPLACE);
    }

    private static void scheduleDaily(Context context, ExistingWorkPolicy policy) {
        long userId = new SessionManager(context).getUserId();
        int minutes = new UserSettings(context, userId).getReminderMinutes();
        Duration delay = ReminderRules.untilDaily(LocalDateTime.now(), minutes / 60, minutes % 60);
        enqueue(context, WORK_DAILY, ReminderWorker.TYPE_DAILY, delay, policy);
    }

    private static void scheduleWeekly(Context context, ExistingWorkPolicy policy) {
        Duration delay = ReminderRules.untilWeekly(LocalDateTime.now(), WEEKLY_DAY, WEEKLY_HOUR, 0);
        enqueue(context, WORK_WEEKLY, ReminderWorker.TYPE_WEEKLY, delay, policy);
    }

    private static void enqueue(Context context, String name, String type, Duration delay, ExistingWorkPolicy policy) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(new Data.Builder().putString(ReminderWorker.KEY_TYPE, type).build())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(name, policy, request);
    }
}
