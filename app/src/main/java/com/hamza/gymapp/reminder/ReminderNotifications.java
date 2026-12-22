package com.hamza.gymapp.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.navigation.NavDeepLinkBuilder;

import com.hamza.gymapp.MainActivity;
import com.hamza.gymapp.R;
import com.hamza.gymapp.logic.report.WeeklyReport;
import com.hamza.gymapp.rest.RestNotifications;
import com.hamza.gymapp.ui.report.WeeklyReportFragment;
import com.hamza.gymapp.ui.workout.WorkoutFormat;

import java.time.LocalDate;

/**
 * Hatırlatıcı bildirimleri ("Hatırlatıcılar" kanalı): antrenman günü, "X gündür antrenman yok"
 * ve Pazartesi sabahı geçen haftanın raporu. Bildirim izni yoksa hiçbir şey gösterilmez.
 */
public final class ReminderNotifications {

    static final String CHANNEL = "reminders";
    private static final int ID_DAILY = 1003;
    private static final int ID_WEEKLY = 1004;

    private ReminderNotifications() {
    }

    private static void ensureChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT);
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    /** "Bugün antrenman günü · Sıradaki: Upper A" */
    static void showTrainingDay(Context context, @Nullable String nextDay) {
        show(context, ID_DAILY, context.getString(R.string.reminder_training_day_title),
                nextText(context, nextDay), openApp(context));
    }

    /** "4 gündür antrenman yok · Sıradaki: Upper A" */
    static void showInactivity(Context context, int days, @Nullable String nextDay) {
        show(context, ID_DAILY, context.getString(R.string.reminder_inactivity_title, days),
                nextText(context, nextDay), openApp(context));
    }

    /** "Geçen haftanın raporu hazır · 4/4 gün · 60 set · 40.152 kg · 13 rekor"; dokununca o haftanın raporu */
    static void showWeeklyReport(Context context, WeeklyReport.Week week, int target) {
        String days = target > 0 ? week.trainingDays + "/" + target : String.valueOf(week.trainingDays);
        String text = context.getString(R.string.weekly_notice_text, days, week.sets,
                WorkoutFormat.volume(week.volumeKg), week.recordCount());
        show(context, ID_WEEKLY, context.getString(R.string.weekly_notice_title), text,
                openWeeklyReport(context, week.start));
    }

    /** Çıkış yapılınca bekleyen hatırlatıcı bildirimleri kalkar */
    public static void cancelAll(Context context) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.cancel(ID_DAILY);
        manager.cancel(ID_WEEKLY);
    }

    private static String nextText(Context context, @Nullable String nextDay) {
        return nextDay != null ? context.getString(R.string.reminder_next_text, nextDay)
                : context.getString(R.string.reminder_text_no_program);
    }

    private static void show(Context context, int id, String title, String text, PendingIntent open) {
        if (!RestNotifications.canPost(context)) return;
        ensureChannel(context);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_nav_progress)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(open);
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException e) {
            // İzin bu arada geri alındıysa bildirim gösterilmez
        }
    }

    /** Uygulamayı açar (açıksa var olan ekran korunur) */
    private static PendingIntent openApp(Context context) {
        Intent intent = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, 2, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Navigation derin bağlantısı: uygulama haftalık rapor ekranında, o haftayla açılır */
    private static PendingIntent openWeeklyReport(Context context, LocalDate weekStart) {
        Bundle args = new Bundle();
        args.putLong(WeeklyReportFragment.ARG_WEEK_START, weekStart.toEpochDay());
        return new NavDeepLinkBuilder(context)
                .setComponentName(MainActivity.class)
                .setGraph(R.navigation.main_graph)
                .setDestination(R.id.weeklyReportFragment)
                .setArguments(args)
                .createPendingIntent();
    }
}
