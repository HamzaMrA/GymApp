package com.hamza.gymapp.ui.exercises;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.MuscleRow;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.repository.WorkoutRepository;
import com.hamza.gymapp.databinding.FragmentExerciseDetailBinding;
import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.records.WeeklyProgress;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.chart.LineChartView;
import com.hamza.gymapp.ui.workout.WorkoutFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * Hareket detayı: görsel, kategori, ana/yardımcı kaslar, açıklama ve atıf.
 * Türkçe açıklama varsa o, yoksa wger'in İngilizce açıklaması gösterilir.
 */
public class ExerciseDetailFragment extends Fragment {

    public static final String ARG_EXERCISE_ID = "exerciseId";
    /** Üst çubuktaki başlık (main_graph.xml'de label="{exerciseName}") */
    public static final String ARG_EXERCISE_NAME = "exerciseName";

    private FragmentExerciseDetailBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExerciseDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ExerciseDetailViewModel viewModel = new ViewModelProvider(this).get(ExerciseDetailViewModel.class);
        viewModel.init(requireArguments().getLong(ARG_EXERCISE_ID));

        viewModel.getExercise().observe(getViewLifecycleOwner(), exercise -> {
            if (exercise == null) return;
            bindExercise(exercise);
            viewModel.loadStats(exercise.isBodyweight);
        });
        viewModel.getStats().observe(getViewLifecycleOwner(), stats -> {
            bindRecords(stats.best);
            bindProgress(stats);
        });
        viewModel.getMuscles().observe(getViewLifecycleOwner(), this::bindMuscles);
    }

    private void bindExercise(Exercise exercise) {
        binding.textName.setText(exercise.name);
        binding.textCategory.setText(CategoryLabels.label(requireContext(), exercise.category));

        // Görsel: yoksa yer tutucu
        boolean hasImage = exercise.imageUrl != null;
        Glide.with(this)
                .load(exercise.imageUrl)
                .placeholder(R.drawable.ic_exercise_placeholder)
                .error(R.drawable.ic_exercise_placeholder)
                .into(binding.imageExercise);
        binding.textNoImage.setVisibility(hasImage ? View.GONE : View.VISIBLE);

        // Açıklama: Türkçe öncelikli; wger'in açıklaması HTML olduğu için metne çevrilir
        if (exercise.descriptionTr != null && !exercise.descriptionTr.isEmpty()) {
            binding.textDescriptionLabel.setText(R.string.detail_description);
            binding.textDescription.setText(exercise.descriptionTr);
        } else if (exercise.descriptionEn != null && !exercise.descriptionEn.trim().isEmpty()) {
            binding.textDescriptionLabel.setText(R.string.detail_description_english);
            binding.textDescription.setText(HtmlCompat.fromHtml(exercise.descriptionEn,
                    HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim());
        } else {
            binding.textDescriptionLabel.setText(R.string.detail_description);
            binding.textDescription.setText(R.string.detail_no_description);
        }

        // Atıf (CC lisansı gereği)
        if (hasImage) {
            String author = exercise.imageAuthor != null ? exercise.imageAuthor : getString(R.string.attribution_unknown_author);
            String license = exercise.imageLicense != null ? exercise.imageLicense : getString(R.string.attribution_unknown_license);
            binding.textAttribution.setText(getString(R.string.attribution_image, author, license));
        } else {
            binding.textAttribution.setText(R.string.attribution_data);
        }
    }

    /** Kullanıcının bu hareketteki en iyileri; kayıt yoksa "Henüz kayıt yok." */
    private void bindRecords(Records.Best best) {
        if (best == null || best.isEmpty()) {
            binding.textRecords.setText(R.string.record_none);
            return;
        }
        List<String> lines = new ArrayList<>();
        if (best.oneRepMax != null) {
            lines.add(getString(R.string.record_best_one_rep_max, FormUtils.formatKg(best.oneRepMax.oneRepMax()),
                    WorkoutFormat.set(best.oneRepMax.weightKg, best.oneRepMax.reps, false),
                    DateFormats.shortDate(best.oneRepMax.epochDay)));
        }
        if (best.heaviest != null) {
            lines.add(getString(R.string.record_best_weight,
                    WorkoutFormat.set(best.heaviest.weightKg, best.heaviest.reps, false),
                    DateFormats.shortDate(best.heaviest.epochDay)));
        }
        if (best.mostReps != null) {
            lines.add(getString(R.string.record_best_reps, best.mostReps.reps,
                    DateFormats.shortDate(best.mostReps.epochDay)));
        }
        binding.textRecords.setText(String.join("\n", lines));
    }

    /**
     * Gelişim grafiği: ağırlıklı harekette haftalık en iyi tahmini 1RM, vücut ağırlığında en çok
     * tekrar. En az iki haftada kayıt yoksa grafik yerine açıklama.
     */
    private void bindProgress(WorkoutRepository.ExerciseStats stats) {
        boolean bodyweight = stats.bodyweight;
        int weeks = stats.weekly.length;
        binding.textProgressInfo.setText(getString(bodyweight ? R.string.progress_info_bodyweight
                : R.string.progress_info_weighted, weeks));
        if (WeeklyProgress.countWeeks(stats.weekly) < 2) {
            binding.chartProgress.setVisibility(View.GONE);
            binding.textProgressSummary.setText(R.string.progress_not_enough);
            return;
        }
        String[] labels = new String[weeks];
        String[] weekLabels = new String[weeks];
        for (int i = 0; i < weeks; i++) {
            labels[i] = DateFormats.shortDate(stats.firstWeek.plusWeeks(i).toEpochDay());
            weekLabels[i] = getString(R.string.progress_week_label, labels[i]);
        }
        LineChartView.Formatter value = bodyweight
                ? v -> getString(R.string.progress_reps, FormUtils.formatNumber(v))
                : v -> FormUtils.formatKg(roundHalf(v));
        binding.chartProgress.setData(stats.weekly, labels, weekLabels, FormUtils::formatNumber, value,
                bodyweight ? 1 : 0);
        binding.chartProgress.setVisibility(View.VISIBLE);

        int first = -1;
        int last = -1;
        for (int i = 0; i < weeks; i++) {
            if (stats.weekly[i] == null) continue;
            if (first < 0) first = i;
            last = i;
        }
        double change = bodyweight ? stats.weekly[last] - stats.weekly[first]
                : roundHalf(stats.weekly[last]) - roundHalf(stats.weekly[first]);
        String sign = change > 0 ? "+" : change < 0 ? "−" : "±";
        String summary = getString(R.string.progress_summary, weekLabels[first], value.format(stats.weekly[first]),
                weekLabels[last], value.format(stats.weekly[last]), sign + value.format(Math.abs(change)),
                WeeklyProgress.countWeeks(stats.weekly), weeks);
        binding.textProgressSummary.setText(summary);
        binding.chartProgress.setContentDescription(summary);
    }

    /** Tahmini değerler 0,5 kg'a yuvarlanarak gösterilir (101,33 → 101,5) */
    private static double roundHalf(double kg) {
        return Math.round(kg * 2) / 2.0;
    }

    private void bindMuscles(List<MuscleRow> muscles) {
        List<String> primary = new ArrayList<>();
        List<String> secondary = new ArrayList<>();
        for (MuscleRow row : muscles) (row.isPrimary ? primary : secondary).add(row.name);
        binding.textPrimaryMuscles.setText(primary.isEmpty() ? "—" : String.join(", ", primary));
        binding.textSecondaryMuscles.setText(secondary.isEmpty() ? "—" : String.join(", ", secondary));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
