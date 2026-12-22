package com.hamza.gymapp.ui.exercises;

import android.app.Application;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.ExerciseListItem;
import com.hamza.gymapp.data.repository.LibraryRepository;
import com.hamza.gymapp.data.repository.WorkoutRepository;

import java.util.List;

/**
 * Hareketler sekmesinin verisi. Arama metni veya kategori değişince liste sorgusu switchMap ile
 * yeniden kurulur.
 */
public class ExercisesViewModel extends AndroidViewModel {

    /** Arama + kategori filtresi (kategori "" = tümü) */
    private static final class Filter {
        final String query;
        final String category;

        Filter(String query, String category) {
            this.query = query;
            this.category = category;
        }
    }

    private final LibraryRepository repository;
    private final MutableLiveData<Filter> filter = new MutableLiveData<>(new Filter("", ""));
    private final LiveData<List<ExerciseListItem>> exercises;

    public ExercisesViewModel(@NonNull Application application) {
        super(application);
        repository = new LibraryRepository(application);
        exercises = Transformations.switchMap(filter,
                f -> repository.observeLibrary(f.query, f.category));
        repository.prepare(); // gömülü temel hareketler (internetsiz)
    }

    public LiveData<List<ExerciseListItem>> getExercises() {
        return exercises;
    }

    /**
     * Seçim modu: hareketi arka planda antrenmana ekler. Seçim ekranı hemen kapandığı için hata
     * mesajı uygulama Context'iyle ana thread'de gösterilir.
     */
    public void addToWorkout(long workoutId, long exerciseId) {
        Application app = getApplication();
        new WorkoutRepository(app).addExercise(workoutId, exerciseId, result -> {
            if (result == null) {
                ContextCompat.getMainExecutor(app).execute(() ->
                        Toast.makeText(app, R.string.error_add_exercise, Toast.LENGTH_LONG).show());
            }
        });
    }

    public LiveData<List<String>> getCategories() {
        return repository.observeCategories();
    }

    public LiveData<LibraryRepository.SyncState> getSyncState() {
        return repository.getSyncState();
    }

    public void setQuery(String query) {
        Filter current = filter.getValue();
        String trimmed = query.trim();
        if (current != null && current.query.equals(trimmed)) return;
        filter.setValue(new Filter(trimmed, current != null ? current.category : ""));
    }

    /** Arama metni veya kategori filtresi uygulanıyor mu? */
    public boolean isFiltering() {
        Filter current = filter.getValue();
        return current != null && (!current.query.isEmpty() || !current.category.isEmpty());
    }

    /** Seçili kategori anahtarı ("" = tümü); döndürmeden sonra Spinner'ı geri kurmak için */
    public String getCategory() {
        Filter current = filter.getValue();
        return current != null ? current.category : "";
    }

    public void setCategory(String category) {
        Filter current = filter.getValue();
        if (current != null && current.category.equals(category)) return;
        filter.setValue(new Filter(current != null ? current.query : "", category));
    }

    /** İlk açılışta tam kütüphaneyi indir (daha önce indirilmediyse). */
    public void syncIfNeeded() {
        if (!repository.hasSynced()) repository.sync();
    }

    /** "Güncelle" butonu */
    public void sync() {
        repository.sync();
    }
}
