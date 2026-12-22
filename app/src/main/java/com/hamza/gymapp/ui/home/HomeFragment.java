package com.hamza.gymapp.ui.home;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.databinding.FragmentHomeBinding;
import com.hamza.gymapp.steps.StepTracker;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.nutrition.NutritionFormat;
import com.hamza.gymapp.ui.nutrition.NutritionSource;
import com.hamza.gymapp.ui.program.ProgramDays;
import com.hamza.gymapp.ui.program.ProgramFormat;
import com.hamza.gymapp.ui.workout.WorkoutFormat;
import com.hamza.gymapp.ui.workout.WorkoutFragment;

import java.util.List;

/**
 * Ana sayfa: karşılama, devam eden antrenman ve sıradaki antrenman kartı.
 * "Başla" sıradaki günü, "Başka gün" seçilen günü veya serbest antrenmanı başlatır.
 * Altta günlük kalori/makro hedefi (dokununca Beslenme ekranı) ve adım kartı.
 */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    @Nullable
    private HomeViewModel.NextWorkout next;
    @Nullable
    private WorkoutListItem inProgress;
    @Nullable
    private NutritionSource.State nutrition;
    /** İzin istendi ve reddedildi: buton ayarları açar */
    private boolean stepPermissionDenied;

    private final ActivityResultLauncher<String> stepPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                stepPermissionDenied = !granted;
                if (granted) StepTracker.get(requireContext()).start();
                bindSteps();
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) binding.textWelcome.setText(getString(R.string.welcome_user, user.name));
        });
        viewModel.getNextWorkout().observe(getViewLifecycleOwner(), nextWorkout -> {
            next = nextWorkout;
            bindNextWorkout();
        });
        viewModel.getTargets().observe(getViewLifecycleOwner(), map -> bindNextWorkout());
        viewModel.getInProgress().observe(getViewLifecycleOwner(), item -> {
            inProgress = item;
            bindInProgress();
            bindNextWorkout();
        });
        viewModel.getOpenWorkout().observe(getViewLifecycleOwner(), this::openWorkout);
        viewModel.getNutrition().observe(getViewLifecycleOwner(), state -> {
            nutrition = state;
            bindNutrition();
            bindSteps();
        });
        binding.cardNutrition.setOnClickListener(v -> Nav.navigate(this, R.id.action_home_to_nutrition));
        binding.buttonNutrition.setOnClickListener(v -> Nav.navigate(this, R.id.action_home_to_nutrition));
        binding.buttonSteps.setOnClickListener(v -> onStepsButton());

        binding.buttonCreateProgram.setOnClickListener(v ->
                Nav.navigate(this, R.id.action_home_to_programSetup));
        binding.buttonStart.setOnClickListener(v -> {
            if (next != null && next.day != null) viewModel.start(next.day.dayId);
        });
        binding.buttonOther.setOnClickListener(v -> {
            if (next != null && next.hasProgram) chooseDay();
            else viewModel.start(null);
        });
        binding.buttonResume.setOnClickListener(v -> {
            if (inProgress != null) openWorkout(inProgress.id);
        });
        binding.buttonDeleteInProgress.setOnClickListener(v -> {
            if (inProgress == null) return;
            long id = inProgress.id;
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.dialog_delete_workout_title)
                    .setMessage(R.string.dialog_delete_workout_message)
                    .setNegativeButton(R.string.button_cancel, null)
                    .setPositiveButton(R.string.button_delete, (d, w) -> viewModel.delete(id))
                    .show();
        });
    }

    private void bindInProgress() {
        binding.cardInProgress.setVisibility(inProgress != null ? View.VISIBLE : View.GONE);
        if (inProgress == null) return;
        binding.textInProgressTitle.setText(inProgress.isPastEntry()
                ? R.string.home_unsaved_past_title : R.string.home_in_progress_title);
        binding.textInProgressName.setText(WorkoutFormat.title(requireContext(), inProgress));
        binding.textInProgressDetail.setText(WorkoutFormat.subtitle(requireContext(), inProgress));
    }

    private void bindNextWorkout() {
        if (next == null) return;
        binding.buttonCreateProgram.setVisibility(next.hasProgram ? View.GONE : View.VISIBLE);
        // Aynı anda tek antrenman: devam eden varken yenisi başlatılmaz
        binding.groupStart.setVisibility(inProgress == null ? View.VISIBLE : View.GONE);
        binding.buttonStart.setVisibility(next.hasProgram ? View.VISIBLE : View.GONE);
        binding.buttonOther.setText(next.hasProgram ? R.string.home_button_other_day : R.string.workout_free);
        if (!next.hasProgram || next.day == null) {
            binding.textNextDayName.setText(R.string.home_no_program);
            binding.textNextExercises.setVisibility(View.GONE);
            return;
        }
        binding.textNextDayName.setText(next.day.name);
        // Her hareket bir satır: "Bench Press — 3 × 6–12 · Hacim · 65 kg"
        StringBuilder lines = new StringBuilder();
        for (ProgramRow row : next.day.exercises) {
            if (lines.length() > 0) lines.append('\n');
            lines.append(row.exerciseName).append(" — ").append(ProgramFormat.detail(requireContext(), row,
                    viewModel.getTargets().getValue()));
        }
        binding.textNextExercises.setText(lines);
        binding.textNextExercises.setVisibility(View.VISIBLE);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Ayarlardan izin verilip dönülmüş olabilir
        if (binding != null && StepTracker.get(requireContext()).hasPermission()) {
            stepPermissionDenied = false;
            StepTracker.get(requireContext()).start();
            bindSteps();
        }
    }

    private void bindNutrition() {
        if (nutrition == null) return;
        binding.cardNutrition.setVisibility(View.VISIBLE);
        binding.textNutritionCalories.setText(NutritionFormat.kcal(requireContext(), nutrition.plan.calories));
        NutritionFormat.bindMacros(requireContext(), binding.nutritionMacros, nutrition.plan);
    }

    /**
     * Adım kartı: sensör ve izin varsa bugünkü adım / hedef + 7 gün ortalaması; izin yoksa açma
     * butonu; sensör yoksa (ör. emülatör) kayıtlı adım varsa onlar ve bilgi, yoksa kart gizli.
     */
    private void bindSteps() {
        if (nutrition == null || binding == null) return;
        StepTracker tracker = StepTracker.get(requireContext());
        int today = nutrition.stepsToday;
        Integer average = nutrition.activity.averageSteps;
        boolean hasData = today > 0 || average != null;
        if (!tracker.hasSensor() && !hasData) {
            binding.cardSteps.setVisibility(View.GONE);
            return;
        }
        binding.cardSteps.setVisibility(View.VISIBLE);
        boolean active = tracker.hasSensor() && tracker.hasPermission();
        boolean showCount = active || hasData;
        binding.textStepsToday.setVisibility(showCount ? View.VISIBLE : View.GONE);
        binding.progressSteps.setVisibility(showCount ? View.VISIBLE : View.GONE);
        binding.textStepsToday.setText(getString(R.string.home_steps_today, NutritionFormat.thousands(today),
                NutritionFormat.thousands(Constants.STEP_GOAL)));
        binding.progressSteps.setProgressCompat(Math.min(100, today * 100 / Constants.STEP_GOAL), false);

        String info;
        if (!tracker.hasSensor()) {
            info = getString(R.string.home_steps_no_sensor);
        } else if (!tracker.hasPermission()) {
            info = getString(stepPermissionDenied ? R.string.home_steps_denied : R.string.home_steps_enable_info);
        } else {
            info = getString(R.string.home_steps_note);
        }
        if (average != null) info = getString(R.string.home_steps_average, NutritionFormat.thousands(average)) + "\n" + info;
        binding.textStepsInfo.setText(info);

        boolean needsPermission = tracker.hasSensor() && !tracker.hasPermission();
        binding.buttonSteps.setVisibility(needsPermission ? View.VISIBLE : View.GONE);
        binding.buttonSteps.setText(stepPermissionDenied ? R.string.home_steps_settings : R.string.home_steps_enable);
    }

    private void onStepsButton() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        if (stepPermissionDenied) {
            // Kalıcı reddedilmiş olabilir: uygulamanın ayar sayfası açılır
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null));
            startActivity(intent);
        } else {
            stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION);
        }
    }

    /** Program günlerinden biri veya serbest antrenman seçilir. */
    private void chooseDay() {
        List<ProgramDays.DayGroup> days = viewModel.getDays();
        String[] labels = new String[days.size() + 1];
        for (int i = 0; i < days.size(); i++) labels[i] = days.get(i).name;
        labels[days.size()] = getString(R.string.workout_free);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_choose_day_title)
                .setItems(labels, (dialog, which) ->
                        viewModel.start(which < days.size() ? days.get(which).dayId : null))
                .show();
    }

    private void openWorkout(@Nullable Long workoutId) {
        if (workoutId == null) return;
        viewModel.consumeOpenWorkout();
        if (workoutId < 0) {
            Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
            return;
        }
        Bundle args = new Bundle();
        args.putLong(WorkoutFragment.ARG_WORKOUT_ID, workoutId);
        Nav.navigate(this, R.id.action_home_to_workout, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
