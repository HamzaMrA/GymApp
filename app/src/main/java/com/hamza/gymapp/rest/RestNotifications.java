package com.hamza.gymapp.rest;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.hamza.gymapp.MainActivity;
import com.hamza.gymapp.R;
import com.hamza.gymapp.logic.workout.RestTimer;

import java.util.Arrays;

/**
 * Dinlenme sayacı bildirimleri. İki kanal: "Dinlenme sayacı" (sessiz, dinlenirken ileri sayan
 * kronometre) ve "Dinlenme bitti" (yüksek önem, ses ve titreşim). Kullanıcı kanalları Android
 * ayarlarından ayrı ayrı kapatabilir. Bildirim izni yoksa hiçbir şey gösterilmez; sayaç ekranda
 * çalışmaya devam eder.
 */
public final class RestNotifications {

    static final String CHANNEL_RUNNING = "rest_running";
    static final String CHANNEL_FINISHED = "rest_finished";
    private static final int ID_RUNNING = 1001;
    private static final int ID_FINISHED = 1002;

    private RestNotifications() {
    }

    /** Kanalları oluşturur (zaten varsa değişmez). */
    static void ensureChannels(Context context) {
        NotificationChannel running = new NotificationChannel(CHANNEL_RUNNING,
                context.getString(R.string.channel_rest_running), NotificationManager.IMPORTANCE_LOW);
        running.setShowBadge(false);
        NotificationChannel finished = new NotificationChannel(CHANNEL_FINISHED,
                context.getString(R.string.channel_rest_finished), NotificationManager.IMPORTANCE_HIGH);
        finished.enableVibration(true);
        finished.setVibrationPattern(new long[]{0, 400, 200, 400});
        context.getSystemService(NotificationManager.class)
                .createNotificationChannels(Arrays.asList(running, finished));
    }

    /** Bildirim gösterilebilir mi (Android 13+ çalışma anı izni ve kullanıcının genel ayarı) */
    public static boolean canPost(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Dinlenirken: ileri sayan kronometre, hedef ve sıradaki set; "Durdur" butonu. */
    static void showRunning(Context context, RestTimer timer) {
        if (!canPost(context)) return;
        ensureChannels(context);
        String text = timer.targetSeconds != null
                ? context.getString(R.string.rest_notification_target, RestTimer.clock(timer.targetSeconds))
                : context.getString(R.string.rest_notification_no_target);
        if (timer.nextSet != null) text += " · " + context.getString(R.string.rest_next_set, timer.nextSet);

        Intent stop = new Intent(context, RestAlarmReceiver.class).setAction(RestAlarmReceiver.ACTION_STOP);
        PendingIntent stopIntent = PendingIntent.getBroadcast(context, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_RUNNING)
                .setSmallIcon(R.drawable.ic_nav_exercises)
                .setContentTitle(context.getString(R.string.rest_notification_title, timer.exerciseName))
                .setContentText(text)
                // Android'in kendi kronometresi: bildirim her saniye güncellenmeden süre ilerler
                .setUsesChronometer(true)
                .setWhen(timer.startedAt)
                .setShowWhen(true)
                .setOngoing(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setContentIntent(openApp(context))
                .addAction(0, context.getString(R.string.rest_stop), stopIntent);
        notify(context, ID_RUNNING, builder);
    }

    /** Hedef doldu: sesli ve titreşimli uyarı. */
    static void showFinished(Context context, RestTimer timer) {
        if (!canPost(context)) return;
        ensureChannels(context);
        String title = context.getString(R.string.rest_notification_finished,
                RestTimer.clock(timer.targetSeconds != null ? timer.targetSeconds : 0));
        String text = timer.nextSet != null
                ? context.getString(R.string.rest_next_set, timer.nextSet)
                : context.getString(R.string.rest_notification_ready);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_FINISHED)
                .setSmallIcon(R.drawable.ic_nav_exercises)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openApp(context));
        notify(context, ID_FINISHED, builder);
    }

    static void cancelAll(Context context) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.cancel(ID_RUNNING);
        manager.cancel(ID_FINISHED);
    }

    private static void notify(Context context, int id, NotificationCompat.Builder builder) {
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException e) {
            // İzin bu arada geri alındıysa bildirim gösterilmez; sayaç ekranda çalışır
        }
    }

    /**
     * Bildirime dokununca ana ekran öne gelir: açıksa var olan örnek kullanılır (açık olan
     * antrenman ekranı korunur); uygulama kapanmışsa Ana sayfa açılır, "Devam et" kartından
     * antrenmana dönülür.
     */
    private static PendingIntent openApp(Context context) {
        Intent intent = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
