package com.hamza.gymapp.ui.workout;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutExerciseWithSets;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.score.SessionScore;
import com.hamza.gymapp.databinding.FragmentWorkoutSummaryBinding;
import com.hamza.gymapp.logic.workout.Progression;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.ShareUtils;
import com.hamza.gymapp.ui.Nav;

import java.util.List;
import java.util.Map;

/**
 * Antrenman bitince açılan özet (seans puanı, rekorlar, hareketler). "Paylaş" özeti metin olarak
 * paylaşır; "Tamam" ile antrenmanın açıldığı ekrana dönülür.
 */
public class WorkoutSummaryFragment extends Fragment {

    public static final String ARG_WORKOUT_ID = "workoutId";

    private FragmentWorkoutSummaryBinding binding;
    private WorkoutSummaryViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWorkoutSummaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(WorkoutSummaryViewModel.class);
        viewModel.init(requireArguments().getLong(ARG_WORKOUT_ID));

        viewModel.getWorkout().observe(getViewLifecycleOwner(), this::bindWorkout);
        viewModel.getExercises().observe(getViewLifecycleOwner(), list -> bindExercises());
        viewModel.getNextTargets().observe(getViewLifecycleOwner(), map -> bindExercises());
        viewModel.getScore().observe(getViewLifecycleOwner(), this::bindScore);
        viewModel.getRecords().observe(getViewLifecycleOwner(), this::bindRecords);
        binding.cardScore.setOnClickListener(v -> WorkoutFormat.showScoreInfo(requireContext()));
        binding.buttonDone.setOnClickListener(v -> Nav.back(this, R.id.workoutSummaryFragment));
        binding.buttonShare.setOnClickListener(v -> share());
    }

    /**
     * Paylaşılan metin: başlık ve tarih, puan, toplamlar, hareketlerin en iyi seti, yeni rekorlar.
     * Ekranda gösterilen (biçimlenmiş) metinlerden kurulur; "sonraki seans" hedefleri eklenmez.
     */
    private void share() {
        StringBuilder text = new StringBuilder();
        String title = binding.textDayName.getText() + " · " + binding.textDate.getText();
        text.append(title);
        SessionScore.Result score = viewModel.getScore().getValue();
        if (score != null && score.total != null) {
            text.append('\n').append(getString(R.string.share_summary_score, score.total,
                    WorkoutFormat.scoreBreakdown(requireContext(), score)));
        }
        text.append('\n').append(binding.textStats.getText());
        if (binding.textDuration.getVisibility() == View.VISIBLE) {
            text.append(" · ").append(binding.textDuration.getText());
        }
        List<WorkoutExerciseWithSets> list = viewModel.getExercises().getValue();
        if (list != null) {
            text.append('\n');
            for (WorkoutExerciseWithSets x : list) {
                if (x.sets.isEmpty() || x.info == null) continue;
                ExerciseSet best = bestSet(x.sets);
                text.append('\n').append(getString(R.string.share_exercise_line, x.info.name,
                        getString(R.string.summary_exercise, x.sets.size(),
                                WorkoutFormat.set(best.weightKg, best.reps, x.info.isBodyweight))));
            }
        }
        if (binding.cardRecords.getVisibility() == View.VISIBLE) {
            text.append("\n\n").append(getString(R.string.summary_records_title)).append(":\n")
                    .append(binding.textRecords.getText());
        }
        text.append("\n\n").append(getString(R.string.share_footer, getString(R.string.app_name)));
        ShareUtils.shareText(requireContext(), title, text.toString());
    }

    private void bindWorkout(@Nullable WorkoutListItem workout) {
        if (workout == null) return;
        Context context = requireContext();
        binding.textDayName.setText(WorkoutFormat.title(context, workout));
        binding.textDate.setText(DateFormats.full(workout.date));
        binding.textStats.setText(getString(R.string.summary_stats, workout.exerciseCount,
                workout.setCount, WorkoutFormat.volume(workout.volumeKg)));
        if (workout.startedAt != null && workout.finishedAt != null) {
            long minutes = Math.max(1, (workout.finishedAt - workout.startedAt) / 60_000);
            binding.textDuration.setText(getString(R.string.summary_duration, (int) minutes));
            binding.textDuration.setVisibility(View.VISIBLE);
        } else {
            binding.textDuration.setVisibility(View.GONE);
        }
    }

    /** Puan hesaplanamadıysa (ör. hiç kıyaslanacak veri yok) kart gizli kalır. */
    private void bindScore(@Nullable SessionScore.Result score) {
        boolean show = score != null && score.total != null;
        binding.cardScore.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        binding.textScore.setText(String.valueOf(score.total));
        binding.textScoreDetail.setText(WorkoutFormat.scoreBreakdown(requireContext(), score));
    }

    /** "Bench Press: tahmini 1RM 98,5 kg (önceki 96 kg)" satırları; rekor yoksa kart gizli */
    private void bindRecords(@Nullable List<WorkoutRepository.ExerciseRecords> list) {
        StringBuilder text = new StringBuilder();
        if (list != null) {
            for (WorkoutRepository.ExerciseRecords x : list) {
                for (Records.NewRecord r : x.records) {
                    if (text.length() > 0) text.append('\n');
                    text.append(WorkoutFormat.newRecord(requireContext(), x.exerciseName, r));
                }
            }
        }
        binding.cardRecords.setVisibility(text.length() > 0 ? View.VISIBLE : View.GONE);
        binding.textRecords.setText(text);
    }

    private void bindExercises() {
        List<WorkoutExerciseWithSets> list = viewModel.getExercises().getValue();
        if (list == null || binding == null) return;
        Map<Long, WorkoutRepository.ExerciseContext> targets = viewModel.getNextTargets().getValue();
        Context context = requireContext();
        SpannableStringBuilder text = new SpannableStringBuilder();
        for (WorkoutExerciseWithSets x : list) {
            if (x.sets.isEmpty()) continue;
            boolean bodyweight = x.info != null && x.info.isBodyweight;
            if (text.length() > 0) text.append("\n\n");
            int start = text.length();
            text.append(x.info != null ? x.info.name : "");
            text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            ExerciseSet best = bestSet(x.sets);
            text.append('\n').append(getString(R.string.summary_exercise, x.sets.size(),
                    WorkoutFormat.set(best.weightKg, best.reps, bodyweight)));
            String next = targets != null ? nextTarget(context, targets.get(x.exercise.id), bodyweight) : null;
            if (next != null) text.append('\n').append(next);
        }
        binding.textExercises.setText(text);
    }

    /** En iyi set: en ağır; eşitse en çok tekrarlı */
    private static ExerciseSet bestSet(List<ExerciseSet> sets) {
        ExerciseSet best = sets.get(0);
        for (ExerciseSet s : sets) {
            if (s.weightKg > best.weightKg || (s.weightKg == best.weightKg && s.reps > best.reps)) best = s;
        }
        return best;
    }

    /** Bu antrenman sayılarak bir sonraki seansın hedefi */
    @Nullable
    private String nextTarget(Context context, @Nullable WorkoutRepository.ExerciseContext ctx,
                              boolean bodyweight) {
        if (ctx == null || ctx.previous == null || ctx.progression.targetWeightKg == null) return null;
        Progression.Result result = ctx.progression;
        double target = result.targetWeightKg;
        if (result.addWeightTip) return getString(R.string.summary_next_add_weight);
        switch (result.change) {
            case INCREASE:
                return getString(R.string.summary_next_increase, FormUtils.formatKg(target),
                        FormUtils.formatKg(target - ctx.previous.referenceWeight()));
            case DECREASE:
                return getString(R.string.summary_next_decrease, FormUtils.formatKg(target));
            default:
                return getString(R.string.summary_next_keep, WorkoutFormat.load(context, target, bodyweight));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
