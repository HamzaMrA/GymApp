package com.hamza.gymapp.rest;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.logic.workout.RestTimer;

/**
 * Dinlenme sayacının yönetimi. Sayacın durumu SharedPreferences'ta saklanır (ekran döndürme ve
 * uygulamanın kapanması sayacı sıfırlamaz) ve LiveData ile ekrana bildirilir. Hedef varsa hedefin
 * dolacağı ana AlarmManager ile tam zamanlı alarm kurulur: ekran kapalıyken veya uygulama arka
 * plandayken de uyarı zamanında gelir. Metotlar her thread'den çağrılabilir.
 */
public final class RestTimerManager {

    private static final String PREFS = "rest_timer";
    private static final String KEY_WORKOUT = "workout_id";
    private static final String KEY_STARTED = "started_at";
    private static final String KEY_STOPPED = "stopped_at";
    private static final String KEY_TARGET = "target_seconds";
    private static final String KEY_EXERCISE = "exercise_name";
    private static final String KEY_NEXT = "next_set";

    /** Activity değil uygulama Context'i tutulur (bellek sızıntısı olmaz) */
    @SuppressLint("StaticFieldLeak")
    private static volatile RestTimerManager instance;

    private final Context context;
    private final SharedPreferences prefs;
    private final MutableLiveData<RestTimer> state;
    @Nullable
    private RestTimer current;

    /** Uygulama boyunca tek örnek (sayacın durumu her ekranda aynı olsun). */
    public static RestTimerManager get(Context context) {
        if (instance == null) {
            synchronized (RestTimerManager.class) {
                if (instance == null) instance = new RestTimerManager(context.getApplicationContext());
            }
        }
        return instance;
    }

    private RestTimerManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.current = read();
        this.state = new MutableLiveData<>(current);
    }

    /** Güncel sayaç; hiç başlatılmadıysa veya temizlendiyse null */
    public LiveData<RestTimer> getState() {
        return state;
    }

    /**
     * Yeni dinlenme başlatır; önceki sayaç, alarmı ve bildirimleri iptal edilir.
     *
     * @param targetSeconds hedef (sn); hedef yoksa null (sadece kronometre)
     * @param nextSet       bildirimde gösterilecek sıradaki set; yoksa null
     */
    public synchronized void start(long workoutId, long startedAt, @Nullable Integer targetSeconds,
                                   String exerciseName, @Nullable String nextSet) {
        // Hedef arka planda okunduğu için art arda iki istek ters sırada gelebilir: eskisi yok sayılır
        if (current != null && current.workoutId == workoutId && startedAt < current.startedAt) return;
        cancelAlarm();
        RestNotifications.cancelAll(context);
        RestTimer timer = new RestTimer(workoutId, startedAt, null, targetSeconds, exerciseName, nextSet);
        update(timer);
        Long targetAt = timer.targetAt();
        if (targetAt != null) scheduleAlarm(targetAt, startedAt);
        RestNotifications.showRunning(context, timer);
    }

    /** Sayacı durdurur (kullanıcı sete girerken); geçen süre ekranda kalır. */
    public synchronized void stop() {
        if (current == null || !current.isRunning()) return;
        cancelAlarm();
        RestNotifications.cancelAll(context);
        update(current.stop(System.currentTimeMillis()));
    }

    /** Antrenman bitti veya silindi: o antrenmanın sayacı tamamen kaldırılır. */
    public synchronized void clear(long workoutId) {
        if (current == null || current.workoutId != workoutId) return;
        cancelAlarm();
        RestNotifications.cancelAll(context);
        update(null);
    }

    /** Çıkış yapıldı: sayaç hangi antrenmana ait olursa olsun kaldırılır (alarm ve bildirimler dahil). */
    public synchronized void clearAll() {
        cancelAlarm();
        RestNotifications.cancelAll(context);
        update(null);
    }

    /** Alarm geldi: aynı sayaç hâlâ çalışıyorsa "Dinlenme bitti" bildirimi gösterilir. */
    synchronized void onTargetReached(long startedAt) {
        if (current == null || !current.isRunning() || current.startedAt != startedAt) return;
        RestNotifications.showFinished(context, current);
    }

    // --- Alarm ---

    private void scheduleAlarm(long triggerAt, long startedAt) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent intent = alarmIntent(startedAt);
        // Android 12+: tam zamanlı alarm izni yoksa tam olmayan alarma düşülür
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent);
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent);
        }
    }

    private void cancelAlarm() {
        context.getSystemService(AlarmManager.class).cancel(alarmIntent(0));
    }

    /** Aynı hedefe giden tek alarm: yeni kurulan eskisinin yerini alır (ek bilgi iptali etkilemez). */
    private PendingIntent alarmIntent(long startedAt) {
        Intent intent = new Intent(context, RestAlarmReceiver.class)
                .setAction(RestAlarmReceiver.ACTION_TARGET)
                .putExtra(RestAlarmReceiver.EXTRA_STARTED_AT, startedAt);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // --- Saklama ---

    private void update(@Nullable RestTimer timer) {
        current = timer;
        write(timer);
        state.postValue(timer);
    }

    private void write(@Nullable RestTimer timer) {
        SharedPreferences.Editor editor = prefs.edit().clear();
        if (timer != null) {
            editor.putLong(KEY_WORKOUT, timer.workoutId)
                    .putLong(KEY_STARTED, timer.startedAt)
                    .putLong(KEY_STOPPED, timer.stoppedAt != null ? timer.stoppedAt : -1)
                    .putInt(KEY_TARGET, timer.targetSeconds != null ? timer.targetSeconds : -1)
                    .putString(KEY_EXERCISE, timer.exerciseName)
                    .putString(KEY_NEXT, timer.nextSet);
        }
        editor.apply();
    }

    @Nullable
    private RestTimer read() {
        if (!prefs.contains(KEY_WORKOUT)) return null;
        long stopped = prefs.getLong(KEY_STOPPED, -1);
        int target = prefs.getInt(KEY_TARGET, -1);
        return new RestTimer(prefs.getLong(KEY_WORKOUT, -1), prefs.getLong(KEY_STARTED, 0),
                stopped >= 0 ? stopped : null, target >= 0 ? target : null,
                prefs.getString(KEY_EXERCISE, ""), prefs.getString(KEY_NEXT, null));
    }
}
