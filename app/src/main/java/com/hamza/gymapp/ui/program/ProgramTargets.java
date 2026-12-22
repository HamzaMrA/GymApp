package com.hamza.gymapp.ui.program;

import android.app.Application;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.repository.WorkoutRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Program satırlarının bir sonraki antrenmandaki hedef ağırlıkları (program hareketi id → kg;
 * null = ilk antrenmanda girilecek). Hedef saklanmaz, geçmişten hesaplanır: program satırları
 * veya antrenman geçmişi değişince yeniden hesaplanır. Program sekmesi, Ana sayfa ve gün
 * düzenleme ekranı aynı değeri gösterir; antrenman başlatılınca da aynı kural kullanılır.
 */
public final class ProgramTargets {

    private final WorkoutRepository repository;
    private final long userId;
    private final MediatorLiveData<Map<Long, Double>> targets = new MediatorLiveData<>();
    /** Hesaplama arka planda sürerken yeni bir istek gelirse eski sonuç atılır */
    private final AtomicInteger generation = new AtomicInteger();
    private List<ProgramRow> rows;

    public ProgramTargets(Application application, long userId, LiveData<List<ProgramRow>> rowsSource) {
        this.repository = new WorkoutRepository(application);
        this.userId = userId;
        targets.addSource(rowsSource, newRows -> {
            rows = newRows;
            reload();
        });
        // Antrenman bitince, düzenlenince veya silinince hedefler değişebilir
        targets.addSource(repository.observeHistory(userId), history -> reload());
    }

    /** Henüz hesaplanmadıysa değeri null; satırlar ağırlıksız gösterilir. */
    public LiveData<Map<Long, Double>> get() {
        return targets;
    }

    private void reload() {
        if (rows == null) return;
        int current = generation.incrementAndGet();
        repository.nextTargets(userId, new ArrayList<>(rows), result -> {
            if (result != null && current == generation.get()) targets.postValue(result);
        });
    }
}
