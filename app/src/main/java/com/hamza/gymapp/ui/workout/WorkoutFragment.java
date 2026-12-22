package com.hamza.gymapp.ui.workout;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.databinding.FragmentWorkoutBinding;
import com.hamza.gymapp.logic.score.SessionScore;
import com.hamza.gymapp.logic.workout.RestTimer;
import com.hamza.gymapp.logic.workout.SetInput;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.exercises.ExerciseDetailFragment;
import com.hamza.gymapp.ui.exercises.ExercisesFragment;

/**
 * Antrenman ekranı. Üç kullanım:
 * - Canlı kayıt: her set ✓ ile onaylanır ve hemen kaydedilir; ekran kapanmaz; "Bitir". Set ✓ olunca
 *   alttaki şeritte dinlenme sayacı başlar (ileri sayar; hareketin hedefi varsa hedefe göre).
 * - Geriye dönük kayıt ve tamamlanmış antrenmanı düzenleme (kayıt modu): ✓ yok, "Kaydet" ekrandaki
 *   tüm değerleri doğrulayıp yazar.
 * Geri tuşu canlı antrenmanı silmez; Ana sayfadan devam edilir.
 */
public class WorkoutFragment extends Fragment {

    public static final String ARG_WORKOUT_ID = "workoutId";

    private FragmentWorkoutBinding binding;
    private WorkoutViewModel viewModel;
    private long workoutId;
    private boolean live;
    /** Tarih (+ saat); tamamlanmış antrenmanda yanına seans puanı eklenir */
    @Nullable
    private String subtitle;

    /** Dinlenme sayacının son durumu; çalışırken şerit her saniye güncellenir */
    @Nullable
    private RestTimer restTimer;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            bindRest();
            if (isRestRunningHere()) ticker.postDelayed(this, 1000);
        }
    };
    /** Bu ekranda bildirim izni durumuna bir kez bakılır */
    private boolean permissionChecked;
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted && isAdded()) {
                    Toast.makeText(requireContext(), R.string.rest_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWorkoutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        workoutId = requireArguments().getLong(ARG_WORKOUT_ID);
        viewModel = new ViewModelProvider(this).get(WorkoutViewModel.class);
        viewModel.init(workoutId);

        WorkoutAdapter adapter = new WorkoutAdapter(new AdapterListener());
        binding.recyclerWorkout.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerWorkout.setAdapter(adapter);

        viewModel.getWorkout().observe(getViewLifecycleOwner(), workout -> {
            if (workout == null) return; // silindiyse olay işleyicisi ekranı kapatır
            live = workout.isLive();
            binding.textTitle.setText(WorkoutFormat.title(requireContext(), workout));
            subtitle = WorkoutFormat.subtitle(requireContext(), workout);
            bindSubtitle();
            int hint;
            if (live) hint = R.string.workout_hint_live;
            else if (workout.isPastEntry()) hint = R.string.workout_hint_record;
            else hint = R.string.workout_hint_edit;
            binding.textHint.setText(hint);
            binding.buttonFinish.setText(live ? R.string.button_finish : R.string.button_save);
            // Canlı antrenmanda ekran açık kalır
            binding.getRoot().setKeepScreenOn(live);
            bindRest();
            if (live) maybeAskNotificationPermission();
        });
        viewModel.getScore().observe(getViewLifecycleOwner(), result -> bindSubtitle());
        viewModel.getRestTimer().observe(getViewLifecycleOwner(), timer -> {
            restTimer = timer;
            restartTicker();
        });
        binding.buttonRestToggle.setOnClickListener(v -> {
            if (isRestRunningHere()) viewModel.stopRest();
            else viewModel.startRestManually();
        });
        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            binding.textEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getEvent().observe(getViewLifecycleOwner(), this::handleEvent);

        binding.buttonAddExercise.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong(ExercisesFragment.ARG_PICK_FOR_WORKOUT, workoutId);
            Nav.navigate(this, R.id.action_workout_to_picker, args);
        });
        binding.buttonFinish.setOnClickListener(v -> onFinishClicked());

        // Geri (sistem tuşu ve üst çubuktaki ok): kayıt modunda kaydedilmemiş değişiklik varsa sorulur
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (viewModel.hasUnsavedChanges()) confirmLeave();
                        else Nav.back(WorkoutFragment.this, R.id.workoutFragment);
                    }
                });
        binding.buttonDelete.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_workout_title)
                .setMessage(R.string.dialog_delete_workout_message)
                .setNegativeButton(R.string.button_cancel, null)
                .setPositiveButton(R.string.button_delete, (d, w) -> viewModel.delete())
                .show());
    }

    private void bindSubtitle() {
        if (binding == null || subtitle == null) return;
        SessionScore.Result score = viewModel.getScore().getValue();
        binding.textSubtitle.setText(score != null && score.total != null
                ? getString(R.string.score_with_subtitle, subtitle, score.total) : subtitle);
    }

    // --- Dinlenme sayacı ---

    @Override
    public void onStart() {
        super.onStart();
        restartTicker();
    }

    @Override
    public void onStop() {
        super.onStop();
        ticker.removeCallbacks(tick);
    }

    private void restartTicker() {
        ticker.removeCallbacks(tick);
        ticker.post(tick);
    }

    /** Sayaç bu antrenmana ait mi (başka antrenmandan kalan sayaç gösterilmez) */
    @Nullable
    private RestTimer restHere() {
        return restTimer != null && restTimer.workoutId == workoutId ? restTimer : null;
    }

    private boolean isRestRunningHere() {
        RestTimer timer = restHere();
        return timer != null && timer.isRunning();
    }

    /** Şerit: sadece canlı antrenmanda; çalışırken süre (ve hedef), durmuşken son dinlenme. */
    private void bindRest() {
        if (binding == null) return;
        binding.groupRest.setVisibility(live ? View.VISIBLE : View.GONE);
        if (!live) return;
        RestTimer timer = restHere();
        long now = System.currentTimeMillis();
        boolean over = false;
        String text;
        if (timer == null) {
            text = getString(R.string.rest_idle);
        } else {
            String elapsed = RestTimer.clock(timer.elapsedSeconds(now));
            if (!timer.isRunning()) {
                text = getString(R.string.rest_stopped, elapsed);
            } else if (timer.targetSeconds == null) {
                text = getString(R.string.rest_running, elapsed);
            } else {
                over = timer.isOverTarget(now);
                String target = RestTimer.clock(timer.targetSeconds);
                text = getString(over ? R.string.rest_running_over : R.string.rest_running_target, elapsed, target);
            }
        }
        binding.textRestTime.setText(text);
        binding.textRestTime.setTextColor(MaterialColors.getColor(binding.textRestTime,
                over ? androidx.appcompat.R.attr.colorPrimary : com.google.android.material.R.attr.colorOnSurface));

        boolean showProgress = timer != null && timer.isRunning() && timer.targetSeconds != null;
        binding.progressRest.setVisibility(showProgress ? View.VISIBLE : View.GONE);
        if (showProgress) {
            binding.progressRest.setMax(timer.targetSeconds);
            binding.progressRest.setProgressCompat((int) Math.min(timer.elapsedSeconds(now), timer.targetSeconds), false);
        }
        binding.buttonRestToggle.setText(timer != null && timer.isRunning() ? R.string.rest_stop : R.string.rest_start);
    }

    /**
     * Android 13+: bildirim izni yoksa ilk canlı antrenmanda kısa açıklamayla bir kez sorulur.
     * Reddedilirse sayaç sadece ekranda çalışır.
     */
    private void maybeAskNotificationPermission() {
        if (permissionChecked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        permissionChecked = true;
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        UserSettings settings = new UserSettings(requireContext(), new SessionManager(requireContext()).getUserId());
        if (settings.wasNotificationPermissionAsked()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.rest_permission_title)
                .setMessage(R.string.rest_permission_message)
                .setNegativeButton(R.string.rest_permission_later, (d, w) -> settings.markNotificationPermissionAsked())
                .setPositiveButton(R.string.rest_permission_allow, (d, w) -> {
                    settings.markNotificationPermissionAsked();
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                })
                .show();
    }

    /** Kaydet / Kaydetmeden çık / Vazgeç */
    private void confirmLeave() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_unsaved_title)
                .setMessage(viewModel.isPastEntry()
                        ? R.string.dialog_unsaved_message_past : R.string.dialog_unsaved_message)
                .setNegativeButton(R.string.button_cancel, null)
                .setNeutralButton(R.string.button_discard, (d, w) -> {
                    viewModel.discardChanges();
                    Nav.back(this, R.id.workoutFragment);
                })
                .setPositiveButton(R.string.button_save, (d, w) -> viewModel.finish())
                .show();
    }

    private void onFinishClicked() {
        if (!live) {
            viewModel.finish();
            return;
        }
        int unconfirmed = viewModel.unconfirmedCount();
        String message = getString(R.string.dialog_finish_message);
        if (unconfirmed > 0) message += "\n" + getString(R.string.dialog_finish_unconfirmed, unconfirmed);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_finish_title)
                .setMessage(message)
                .setNegativeButton(R.string.button_cancel, null)
                .setPositiveButton(R.string.button_finish, (d, w) -> viewModel.finish())
                .show();
    }

    private void handleEvent(@Nullable WorkoutViewModel.Event event) {
        if (event == null) return;
        viewModel.consumeEvent();
        switch (event.type) {
            case SUMMARY: {
                Bundle args = new Bundle();
                args.putLong(WorkoutSummaryFragment.ARG_WORKOUT_ID, workoutId);
                Nav.navigate(this, R.id.action_workout_to_summary, args);
                break;
            }
            case SAVED:
                Toast.makeText(requireContext(), R.string.workout_saved, Toast.LENGTH_SHORT).show();
                Nav.back(this, R.id.workoutFragment);
                break;
            case EMPTY_DELETED:
                Toast.makeText(requireContext(), R.string.workout_empty_deleted, Toast.LENGTH_LONG).show();
                Nav.back(this, R.id.workoutFragment);
                break;
            case DELETED:
                Toast.makeText(requireContext(), R.string.workout_deleted, Toast.LENGTH_SHORT).show();
                Nav.back(this, R.id.workoutFragment);
                break;
            case INVALID:
                Toast.makeText(requireContext(), event.message, Toast.LENGTH_LONG).show();
                binding.recyclerWorkout.smoothScrollToPosition(event.position);
                break;
            case ERROR:
            default:
                Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
                break;
        }
    }

    /** Liste satırlarından gelen işlemler */
    private final class AdapterListener implements WorkoutAdapter.Listener {
        @Override
        public void onExerciseClick(long exerciseId, String name) {
            Bundle args = new Bundle();
            args.putLong(ExerciseDetailFragment.ARG_EXERCISE_ID, exerciseId);
            args.putString(ExerciseDetailFragment.ARG_EXERCISE_NAME, name);
            Nav.navigate(WorkoutFragment.this, R.id.action_workout_to_exerciseDetail, args);
        }

        @Override
        public void onSetDone(long setId, SetInput input) {
            viewModel.setDone(setId, input);
        }

        @Override
        public void onSetUndone(long setId, double weightKg, int reps) {
            viewModel.setUndone(setId, weightKg, reps);
        }

        @Override
        public void onDraftChanged(long setId, String weightText, String repsText) {
            viewModel.updateDraft(setId, weightText, repsText);
        }

        @Nullable
        @Override
        public String[] draft(long setId) {
            return viewModel.draft(setId);
        }

        @Override
        public void onAddSet(long workoutExerciseId) {
            viewModel.addSet(workoutExerciseId);
        }

        @Override
        public void onRemoveSet(long workoutExerciseId, int setCount) {
            if (setCount > 1) {
                viewModel.removeLastSet(workoutExerciseId);
                return;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.dialog_remove_exercise_title)
                    .setMessage(R.string.dialog_remove_exercise_message)
                    .setNegativeButton(R.string.button_cancel, null)
                    .setPositiveButton(R.string.button_delete, (d, w) -> viewModel.removeLastSet(workoutExerciseId))
                    .show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        ticker.removeCallbacks(tick);
        binding = null;
    }
}
