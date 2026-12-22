package com.hamza.gymapp.ui.program;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.databinding.FragmentDayEditBinding;
import com.hamza.gymapp.logic.program.ProgramEditor;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.exercises.ExercisesFragment;

/** Program günü düzenleme: hareket ekle / sil / sırala; harekete dokununca ayarları açılır. */
public class DayEditFragment extends Fragment {

    public static final String ARG_DAY_ID = "dayId";
    /** Üst çubuktaki başlıkta kullanılır */
    public static final String ARG_DAY_NAME = "dayName";

    private FragmentDayEditBinding binding;
    private DayEditViewModel viewModel;
    private DayEditAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDayEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DayEditViewModel.class);
        viewModel.init(requireArguments().getLong(ARG_DAY_ID));

        adapter = new DayEditAdapter(new DayEditAdapter.Listener() {
            @Override
            public void onOpen(ProgramRow row) {
                Bundle args = new Bundle();
                args.putLong(ExerciseSettingsFragment.ARG_PROGRAM_EXERCISE_ID, row.programExerciseId);
                Nav.navigate(DayEditFragment.this, R.id.action_dayEdit_to_exerciseSettings, args);
            }

            @Override
            public void onMove(ProgramRow row, int delta) {
                viewModel.move(row.programExerciseId, delta);
            }

            @Override
            public void onRemove(ProgramRow row) {
                confirmRemove(row);
            }
        });
        binding.recyclerDay.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerDay.setAdapter(adapter);

        viewModel.getRows().observe(getViewLifecycleOwner(), adapter::submit);
        viewModel.getTargets().observe(getViewLifecycleOwner(), adapter::setTargets);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::showResult);

        binding.buttonAddExercise.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLongArray(ExercisesFragment.ARG_EXCLUDED_IDS, viewModel.dayExerciseIds());
            Nav.navigate(this, R.id.action_dayEdit_to_picker, args);
        });

        // Seçicinin döndürdüğü hareket günün sonuna eklenir; değer işlenince boşaltılır
        // (döndürmede veya geri gelişte aynı hareket ikinci kez eklenmesin)
        SavedStateHandle handle = NavHostFragment.findNavController(this)
                .getBackStackEntry(R.id.dayEditFragment).getSavedStateHandle();
        handle.<Long>getLiveData(ExercisesFragment.RESULT_PICKED_EXERCISE)
                .observe(getViewLifecycleOwner(), exerciseId -> {
                    if (exerciseId == null) return;
                    handle.set(ExercisesFragment.RESULT_PICKED_EXERCISE, null);
                    viewModel.add(exerciseId);
                });
    }

    /** Son hareket silinemez; diğerlerinde onay sorulur. */
    private void confirmRemove(ProgramRow row) {
        if (!ProgramEditor.canDelete(adapter.getItemCount())) {
            Toast.makeText(requireContext(), R.string.error_last_exercise, Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_day_remove_title)
                .setMessage(getString(R.string.dialog_day_remove_message, row.exerciseName))
                .setNegativeButton(R.string.button_cancel, null)
                .setPositiveButton(R.string.button_delete, (d, w) -> viewModel.remove(row.programExerciseId))
                .show();
    }

    /** Başarılı işlemde liste zaten güncellenir; sadece hatalar gösterilir. */
    private void showResult(@Nullable ProgramRepository.EditResult result) {
        if (result == null) return;
        viewModel.consumeResult();
        int message;
        switch (result) {
            case DUPLICATE:
                message = R.string.error_duplicate_exercise;
                break;
            case LAST_EXERCISE:
                message = R.string.error_last_exercise;
                break;
            case ERROR:
                message = R.string.error_generic;
                break;
            case OK:
            default:
                return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
