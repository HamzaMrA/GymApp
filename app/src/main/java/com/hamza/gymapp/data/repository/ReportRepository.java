package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.util.Log;

import com.hamza.gymapp.data.dao.ProfileDao;
import com.hamza.gymapp.data.dao.ReportSetRow;
import com.hamza.gymapp.data.dao.WorkoutDao;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.logic.report.MuscleGroup;
import com.hamza.gymapp.logic.report.WeeklyReport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * Haftalık rapor ve "Bu hafta" kartının verisi: kayıtlar bir kez okunur, haftalar
 * logic/report'ta hesaplanır (hafta değiştirmek yeni sorgu gerektirmez).
 */
public class ReportRepository {

    private static final String TAG = "ReportRepository";

    private final WorkoutDao workoutDao;
    private final ProfileDao profileDao;
    private final ExecutorService executor;

    public ReportRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        workoutDao = db.workoutDao();
        profileDao = db.profileDao();
        executor = AppDatabase.databaseExecutor;
    }

    /** Kullanıcının tüm onaylı setleri, hareketlerin kasları ve haftalık gün hedefi; hata olursa null. */
    public void load(long userId, WorkoutRepository.Callback<WeeklyReport.Data> callback) {
        executor.execute(() -> {
            try {
                callback.onComplete(loadSync(userId));
            } catch (RuntimeException e) {
                Log.e(TAG, "Rapor verisi okunamadı", e);
                callback.onComplete(null);
            }
        });
    }

    /** Arka plan thread'inde (ör. haftalık rapor bildirimi işi) doğrudan okuma */
    public WeeklyReport.Data loadSync(long userId) {
        List<WeeklyReport.SetRow> rows = new ArrayList<>();
        for (ReportSetRow r : workoutDao.reportSets(userId)) {
            rows.add(new WeeklyReport.SetRow(r.workoutId, r.date, r.exerciseId, r.exerciseName,
                    r.bodyweight, r.weightKg, r.reps));
        }
        Map<Long, List<MuscleGroup.Link>> muscles = new HashMap<>();
        for (ExerciseMuscle m : workoutDao.reportMuscles(userId)) {
            List<MuscleGroup.Link> links = muscles.get(m.exerciseId);
            if (links == null) {
                links = new ArrayList<>();
                muscles.put(m.exerciseId, links);
            }
            links.add(new MuscleGroup.Link(m.muscleId, m.isPrimary));
        }
        Profile profile = profileDao.findByUserId(userId);
        int target = profile != null ? profile.weeklyDaysEstimate : 0;
        return new WeeklyReport.Data(rows, muscles, target);
    }
}
