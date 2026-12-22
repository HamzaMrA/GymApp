package com.hamza.gymapp.ui.workout;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.dao.WorkoutExerciseWithSets;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.logic.score.SessionScore;

import java.util.List;
import java.util.Map;

/** Antrenman özeti: antrenman, hareketleri/setleri ve bir sonraki seansın hedefleri. */
public class WorkoutSummaryViewModel extends AndroidViewModel {

    private final WorkoutRepository repository;
    private final MutableLiveData<Map<Long, WorkoutRepository.ExerciseContext>> nextTargets =
            new MutableLiveData<>();
    private final MutableLiveData<SessionScore.Result> score = new MutableLiveData<>();
    private final MutableLiveData<List<WorkoutRepository.ExerciseRecords>> records = new MutableLiveData<>();
    private LiveData<WorkoutListItem> workout;
    private LiveData<List<WorkoutExerciseWithSets>> exercises;

    public WorkoutSummaryViewModel(@NonNull Application application) {
        super(application);
        repository = new WorkoutRepository(application);
    }

    public void init(long workoutId) {
        if (workout != null) return;
        workout = repository.observeItem(workoutId);
        exercises = repository.observeExercises(workoutId);
        repository.loadNextTargets(workoutId, result -> {
            if (result != null) nextTargets.postValue(result);
        });
        repository.loadScore(workoutId, result -> {
            if (result != null) score.postValue(result);
        });
        repository.loadNewRecords(workoutId, result -> {
            if (result != null) records.postValue(result);
        });
    }

    public LiveData<WorkoutListItem> getWorkout() {
        return workout;
    }

    public LiveData<List<WorkoutExerciseWithSets>> getExercises() {
        return exercises;
    }

    /** Bu antrenmanda kırılan rekorlar (hareket başına) */
    public LiveData<List<WorkoutRepository.ExerciseRecords>> getRecords() {
        return records;
    }

    /** Seans puanı ve kırılımı (hesaplanınca) */
    public LiveData<SessionScore.Result> getScore() {
        return score;
    }

    /** Anahtar: workout_exercises id */
    public LiveData<Map<Long, WorkoutRepository.ExerciseContext>> getNextTargets() {
        return nextTargets;
    }
}
