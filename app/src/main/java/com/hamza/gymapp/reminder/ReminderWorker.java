package com.hamza.gymapp.reminder;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.ProgramDay;
import com.hamza.gymapp.data.repository.ReportRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.logic.program.Rotation;
import com.hamza.gymapp.logic.records.WeeklyProgress;
import com.hamza.gymapp.logic.reminder.ReminderRules;
import com.hamza.gymapp.logic.report.WeeklyReport;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Arka plan işi (WorkManager, kendi thread'inde çalışır): günlük hatırlatıcı kontrolü veya
 * Pazartesi raporu bildirimi. Ayar kapalıysa bir sonraki iş kurulmaz; ayar açılınca ya da
 * uygulama açılınca yeniden kurulur.
 */
public class ReminderWorker extends Worker {

    private static final String TAG = "ReminderWorker";
    static final String KEY_TYPE = "type";
    static final String TYPE_DAILY = "daily";
    static final String TYPE_WEEKLY = "weekly";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SessionManager session = new SessionManager(context);
        if (!session.isLoggedIn()) return Result.success(); // çıkış yapılmış: yeniden kurulmaz
        long userId = session.getUserId();
        boolean weekly = TYPE_WEEKLY.equals(getInputData().getString(KEY_TYPE));
        boolean again = true;
        try {
            again = weekly ? weekly(context, userId) : daily(context, userId);
        } catch (RuntimeException e) {
            Log.e(TAG, "Hatırlatıcı çalışamadı", e);
        }
        if (again) {
            if (weekly) ReminderScheduler.scheduleNextWeekly(context);
            else ReminderScheduler.scheduleNextDaily(context);
        }
        return Result.success();
    }

    /** @return hatırlatıcı açık mı (bir sonraki gün yeniden kurulsun mu) */
    private boolean daily(Context context, long userId) {
        AppDatabase db = AppDatabase.getInstance(context);
        Profile profile = db.profileDao().findByUserId(userId);
        if (profile == null || (profile.preferredDaysMask == 0 && profile.inactivityReminderDays <= 0)) return false;
        UserSettings settings = new UserSettings(context, userId);
        LocalDate today = LocalDate.now();
        Long last = db.workoutDao().lastCompletedDate(userId);
        boolean trainedToday = db.workoutDao().countOnDate(userId, today.toEpochDay()) > 0;
        ReminderRules.Decision decision = ReminderRules.daily(today, profile.preferredDaysMask,
                profile.inactivityReminderDays, last != null ? LocalDate.ofEpochDay(last) : null, trainedToday,
                dayOrNull(settings.getLastTrainingNotice()), dayOrNull(settings.getLastInactivityNotice()));
        if (decision.kind == ReminderRules.Kind.TRAINING_DAY) {
            ReminderNotifications.showTrainingDay(context, nextDayName(db, userId));
            settings.setLastTrainingNotice(today.toEpochDay());
        } else if (decision.kind == ReminderRules.Kind.INACTIVITY) {
            ReminderNotifications.showInactivity(context, decision.daysSince, nextDayName(db, userId));
            settings.setLastInactivityNotice(today.toEpochDay());
        }
        return true;
    }

    /** @return bildirim açık mı */
    private boolean weekly(Context context, long userId) {
        if (!new UserSettings(context, userId).isWeeklyReportEnabled()) return false;
        LocalDate lastWeek = WeeklyProgress.weekStart(LocalDate.now()).minusWeeks(1);
        WeeklyReport.Data data = new ReportRepository(context).loadSync(userId);
        WeeklyReport.Week week = WeeklyReport.week(data, lastWeek);
        if (week.workouts > 0) ReminderNotifications.showWeeklyReport(context, week, data.weeklyTarget);
        return true;
    }

    @Nullable
    private static LocalDate dayOrNull(long epochDay) {
        return epochDay >= 0 ? LocalDate.ofEpochDay(epochDay) : null;
    }

    /** Sıradaki program gününün adı (Ana sayfadaki ile aynı kural); programı yoksa null */
    @Nullable
    private static String nextDayName(AppDatabase db, long userId) {
        List<ProgramDay> days = db.programDao().activeDays(userId);
        List<Integer> positions = new ArrayList<>();
        for (ProgramDay day : days) positions.add(day.position);
        int index = Rotation.nextIndex(positions, db.programDao().lastCompletedDayPosition(userId));
        return index >= 0 ? days.get(index).name : null;
    }
}
