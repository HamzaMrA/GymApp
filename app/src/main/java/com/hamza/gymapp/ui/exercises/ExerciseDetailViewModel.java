package com.hamza.gymapp.ui.exercises;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.dao.MuscleRow;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.repository.LibraryRepository;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.data.session.SessionManager;

import java.util.List;

/** Hareket detayının verisi: hareket + kasları + kullanıcının bu hareketteki rekorları ve gelişimi. */
public class ExerciseDetailViewModel extends AndroidViewModel {

    private final LibraryRepository repository;
    private LiveData<Exercise> exercise;
    private LiveData<List<MuscleRow>> muscles;
    private final MutableLiveData<WorkoutRepository.ExerciseStats> stats = new MutableLiveData<>();
    private long exerciseId = -1;
    private boolean statsRequested;

    public ExerciseDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new LibraryRepository(application);
    }

    /** Sorgular bir kez kurulur (döndürmede tekrar kurulmaz). */
    public void init(long exerciseId) {
        if (exercise != null) return;
        this.exerciseId = exerciseId;
        exercise = repository.observeExercise(exerciseId);
        muscles = repository.observeMuscles(exerciseId);
    }

    public LiveData<Exercise> getExercise() {
        return exercise;
    }

    /** Rekorlar ve gelişim bir kez okunur (vücut ağırlığı bilgisi hareket yüklenince belli olur). */
    public void loadStats(boolean bodyweight) {
        if (statsRequested || exerciseId < 0) return;
        statsRequested = true;
        long userId = new SessionManager(getApplication()).getUserId();
        new WorkoutRepository(getApplication()).loadExerciseStats(userId, exerciseId, bodyweight, result -> {
            if (result != null) stats.postValue(result);
        });
    }

    public LiveData<WorkoutRepository.ExerciseStats> getStats() {
        return stats;
    }

    public LiveData<List<MuscleRow>> getMuscles() {
        return muscles;
    }
}
