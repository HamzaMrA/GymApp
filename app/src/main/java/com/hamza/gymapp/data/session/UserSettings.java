package com.hamza.gymapp.data.session;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Küçük uygulama ayarları (SharedPreferences "settings"). Kullanıcıya özel ayarların anahtarı
 * kullanıcı id'sini içerir: aynı telefonda birden çok hesap birbirinin ayarını değiştirmez.
 */
public class UserSettings {

    private static final String PREFS = "settings";
    private static final String KEY_REST_WARNINGS = "rest_warnings_";
    private static final String KEY_REMINDER_TIME = "reminder_minutes_";
    private static final String KEY_WEEKLY_REPORT = "weekly_report_notice_";
    private static final String KEY_LAST_INACTIVITY = "last_inactivity_notice_";
    private static final String KEY_LAST_TRAINING = "last_training_notice_";
    private static final String KEY_CALORIE_ADJUST = "calorie_adjust_";
    private static final String KEY_CALORIE_ADJUST_DAY = "calorie_adjust_day_";
    /** Hatırlatıcının varsayılan saati: 18:00 (gün içindeki dakika) */
    public static final int DEFAULT_REMINDER_MINUTES = 18 * 60;
    /** Bildirim izni uygulama genelindedir; bir kez açıklama gösterilip sorulur */
    private static final String KEY_NOTIFICATION_ASKED = "notification_permission_asked";

    private final SharedPreferences prefs;
    private final long userId;

    public UserSettings(Context context, long userId) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.userId = userId;
    }

    /** Dinlenme hedefi dolunca uyarı verilsin mi (varsayılan açık); kapalıysa sayaç sadece ileri sayar. */
    public boolean isRestWarningsEnabled() {
        return prefs.getBoolean(KEY_REST_WARNINGS + userId, true);
    }

    public void setRestWarningsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_REST_WARNINGS + userId, enabled).apply();
    }

    /** Hatırlatıcı saati, gece yarısından itibaren dakika (18:00 = 1080) */
    public int getReminderMinutes() {
        return prefs.getInt(KEY_REMINDER_TIME + userId, DEFAULT_REMINDER_MINUTES);
    }

    public void setReminderMinutes(int minutes) {
        prefs.edit().putInt(KEY_REMINDER_TIME + userId, minutes).apply();
    }

    /** Pazartesi sabahı "geçen haftanın raporu" bildirimi (varsayılan açık) */
    public boolean isWeeklyReportEnabled() {
        return prefs.getBoolean(KEY_WEEKLY_REPORT + userId, true);
    }

    public void setWeeklyReportEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WEEKLY_REPORT + userId, enabled).apply();
    }

    /** Son "X gündür antrenman yok" bildiriminin günü; yoksa -1 */
    public long getLastInactivityNotice() {
        return prefs.getLong(KEY_LAST_INACTIVITY + userId, -1);
    }

    public void setLastInactivityNotice(long epochDay) {
        prefs.edit().putLong(KEY_LAST_INACTIVITY + userId, epochDay).apply();
    }

    /** Son "bugün antrenman günü" bildiriminin günü; yoksa -1 */
    public long getLastTrainingNotice() {
        return prefs.getLong(KEY_LAST_TRAINING + userId, -1);
    }

    public void setLastTrainingNotice(long epochDay) {
        prefs.edit().putLong(KEY_LAST_TRAINING + userId, epochDay).apply();
    }

    /** Kilo eğilimine göre uygulanan kalori değişikliği (kcal, eksi olabilir; varsayılan 0) */
    public int getCalorieAdjustment() {
        return prefs.getInt(KEY_CALORIE_ADJUST + userId, 0);
    }

    /** Değişikliği ve uygulandığı günü yazar (yeni öneri bir süre beklenir) */
    public void setCalorieAdjustment(int kcal, long epochDay) {
        prefs.edit().putInt(KEY_CALORIE_ADJUST + userId, kcal)
                .putLong(KEY_CALORIE_ADJUST_DAY + userId, epochDay).apply();
    }

    /** Son kalori değişikliğinin günü; yoksa -1 */
    public long getCalorieAdjustmentDay() {
        return prefs.getLong(KEY_CALORIE_ADJUST_DAY + userId, -1);
    }

    public boolean wasNotificationPermissionAsked() {
        return prefs.getBoolean(KEY_NOTIFICATION_ASKED, false);
    }

    public void markNotificationPermissionAsked() {
        prefs.edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply();
    }
}
