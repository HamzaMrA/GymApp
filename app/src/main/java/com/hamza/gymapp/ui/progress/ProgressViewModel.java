package com.hamza.gymapp.ui.progress;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.repository.ReportRepository;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.logic.report.WeeklyReport;
import com.hamza.gymapp.logic.score.SessionScore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** İlerleme sekmesinin verisi: tamamlanan antrenmanlar, seans puanları ve "Bu hafta" kartı. */
public class ProgressViewModel extends AndroidViewModel {

    private final LiveData<List<WorkoutListItem>> history;
    /** Antrenman id → seans puanı; liste değişince yeniden hesaplanır */
    private final MediatorLiveData<Map<Long, Integer>> scores = new MediatorLiveData<>();
    /** Haftalık rapor verisi ("Bu hafta" kartı); liste değişince yeniden okunur */
    private final MediatorLiveData<WeeklyReport.Data> report = new MediatorLiveData<>();
    private final WorkoutRepository repository;
    private final ReportRepository reportRepository;
    private final long userId;
    /** Hesap sürerken liste yeniden değişirse eski sonuç atılır */
    private final AtomicInteger generation = new AtomicInteger();
    private final AtomicInteger reportGeneration = new AtomicInteger();

    public ProgressViewModel(@NonNull Application application) {
        super(application);
        userId = new SessionManager(application).getUserId();
        repository = new WorkoutRepository(application);
        reportRepository = new ReportRepository(application);
        history = repository.observeHistory(userId);
        scores.addSource(history, this::loadScores);
        report.addSource(history, list -> loadReport());
    }

    private void loadScores(@Nullable List<WorkoutListItem> list) {
        if (list == null) return;
        List<Long> ids = new ArrayList<>();
        for (WorkoutListItem item : list) ids.add(item.id);
        int current = generation.incrementAndGet();
        repository.loadScores(ids, result -> {
            if (result == null || current != generation.get()) return;
            Map<Long, Integer> totals = new HashMap<>();
            for (Map.Entry<Long, SessionScore.Result> e : result.entrySet()) {
                if (e.getValue() != null && e.getValue().total != null) totals.put(e.getKey(), e.getValue().total);
            }
            scores.postValue(totals);
        });
    }

    private void loadReport() {
        int current = reportGeneration.incrementAndGet();
        reportRepository.load(userId, result -> {
            if (result != null && current == reportGeneration.get()) report.postValue(result);
        });
    }

    public LiveData<WeeklyReport.Data> getReport() {
        return report;
    }

    public LiveData<Map<Long, Integer>> getScores() {
        return scores;
    }

    public LiveData<List<WorkoutListItem>> getHistory() {
        return history;
    }
}
