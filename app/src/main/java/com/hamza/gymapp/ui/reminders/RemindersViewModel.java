package com.hamza.gymapp.ui.reminders;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.reminder.ReminderScheduler;

/**
 * Hatırlatıcı ayarları: günler ve "antrenman yok" eşiği profilde (veritabanı), saat ve haftalık
 * rapor tercihi SharedPreferences'ta. Her değişiklikte ilgili arka plan işi yeniden kurulur.
 */
public class RemindersViewModel extends AndroidViewModel {

    private final long userId;
    private final ProfileRepository repository;
    private final UserSettings settings;
    private final LiveData<Profile> profile;

    public RemindersViewModel(@NonNull Application application) {
        super(application);
        userId = new SessionManager(application).getUserId();
        repository = new ProfileRepository(application);
        settings = new UserSettings(application, userId);
        profile = repository.observeProfile(userId);
    }

    public LiveData<Profile> getProfile() {
        return profile;
    }

    /** Günler veya eşik değişti; ikisi de kapalıysa günlük iş iptal edilir */
    public void saveDays(int mask, int inactivityDays) {
        repository.updateReminders(userId, mask, inactivityDays);
        if (mask == 0 && inactivityDays <= 0) ReminderScheduler.cancelDaily(getApplication());
        else ReminderScheduler.rescheduleDaily(getApplication());
    }

    public int getReminderMinutes() {
        return settings.getReminderMinutes();
    }

    public void saveTime(int minutes) {
        settings.setReminderMinutes(minutes);
        ReminderScheduler.rescheduleDaily(getApplication());
    }

    public boolean isWeeklyReportEnabled() {
        return settings.isWeeklyReportEnabled();
    }

    public void setWeeklyReportEnabled(boolean enabled) {
        settings.setWeeklyReportEnabled(enabled);
        if (enabled) ReminderScheduler.rescheduleWeekly(getApplication());
        else ReminderScheduler.cancelWeekly(getApplication());
    }

    public boolean wasPermissionAsked() {
        return settings.wasNotificationPermissionAsked();
    }

    public void markPermissionAsked() {
        settings.markNotificationPermissionAsked();
    }
}
