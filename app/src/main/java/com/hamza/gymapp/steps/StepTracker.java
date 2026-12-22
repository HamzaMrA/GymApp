package com.hamza.gymapp.steps;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.hamza.gymapp.data.repository.BodyRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.logic.steps.StepSplit;

import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Adım sayar: adım sensörünü (TYPE_STEP_COUNTER) dinler, arka plan servisi yoktur. Sensör telefon
 * açıldığından beri atılan toplam adımı verir. Dinleyici uygulama süreci boyunca kayıtlı kalır;
 * bazı cihazlarda sayaç yalnızca dinleyici varken artar ve süreç kapalıyken atılan adımlar
 * sayılmaz. İki okuma arasındaki fark StepSplit ile günlere bölünür. Son okuma SharedPreferences
 * "steps" içinde tutulur.
 */
public final class StepTracker implements SensorEventListener {

    private static final String TAG = "StepTracker";
    private static final String PREFS = "steps";
    private static final String KEY_LAST_COUNTER = "last_counter";
    private static final String KEY_LAST_TIME = "last_time";
    /** Yürürken her adımda olay gelir; veritabanına en fazla bu aralıkla yazılır */
    private static final long MIN_INTERVAL_MS = 10_000;

    private static volatile StepTracker instance;

    private final Context context;
    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final SharedPreferences prefs;
    private final BodyRepository repository;
    /** Okumalar sırayla işlenir: iki okuma aynı anda son değeri değiştirmesin */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean listening;
    private long lastProcessedAt;

    private StepTracker(Context context) {
        this.context = context.getApplicationContext();
        sensorManager = (SensorManager) this.context.getSystemService(Context.SENSOR_SERVICE);
        sensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) : null;
        prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        repository = new BodyRepository(this.context);
    }

    public static StepTracker get(Context context) {
        if (instance == null) {
            synchronized (StepTracker.class) {
                if (instance == null) instance = new StepTracker(context);
            }
        }
        return instance;
    }

    public boolean hasSensor() {
        return sensor != null;
    }

    /** Android 10+ "Fiziksel aktivite" izni gerekir; daha eski sürümlerde izin yok */
    public boolean hasPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true;
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Sensör ve izin varsa dinlemeye başlar (ana ekran açılınca ve izin verilince çağrılır) */
    public void start() {
        if (listening || sensor == null || !hasPermission()) return;
        listening = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL);
        lastProcessedAt = 0;
    }

    /** Dinlemeyi bırakır (hesaptan çıkışta) */
    public void stop() {
        if (!listening) return;
        sensorManager.unregisterListener(this);
        listening = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        long now = System.currentTimeMillis();
        if (now - lastProcessedAt < MIN_INTERVAL_MS) return;
        lastProcessedAt = now;
        long counter = (long) event.values[0];
        long bootTime = now - SystemClock.elapsedRealtime();
        long userId = new SessionManager(context).getUserId();
        if (userId < 0) return;
        executor.execute(() -> record(userId, counter, now, bootTime));
    }

    /** İlk okumada sadece başlangıç noktası kaydedilir; sonrakilerde fark günlere eklenir */
    private void record(long userId, long counter, long now, long bootTime) {
        try {
            if (prefs.contains(KEY_LAST_COUNTER)) {
                Map<Long, Integer> split = StepSplit.split(prefs.getLong(KEY_LAST_COUNTER, 0),
                        prefs.getLong(KEY_LAST_TIME, now), counter, now, bootTime, ZoneId.systemDefault());
                if (!split.isEmpty()) repository.addStepsSync(userId, split);
            }
            prefs.edit().putLong(KEY_LAST_COUNTER, counter).putLong(KEY_LAST_TIME, now).apply();
        } catch (RuntimeException e) {
            Log.e(TAG, "Adım kaydedilemedi", e);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Adım sayacında doğruluk değişimi kullanılmaz
    }
}
