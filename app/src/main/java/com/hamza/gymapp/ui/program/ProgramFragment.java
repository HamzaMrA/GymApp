package com.hamza.gymapp.ui.program;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.R;
import com.hamza.gymapp.databinding.FragmentProgramBinding;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.exercises.ExerciseDetailFragment;

/** Program sekmesi: aktif programın günleri ve hareketleri; sıradaki gün işaretli. */
public class ProgramFragment extends Fragment {

    private FragmentProgramBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProgramBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProgramViewModel viewModel = new ViewModelProvider(this).get(ProgramViewModel.class);

        // Harekete dokununca detayını (görsel, açıklama, kaslar) aç; "Düzenle" gün düzenlemeyi açar
        ProgramAdapter adapter = new ProgramAdapter(row -> {
            Bundle args = new Bundle();
            args.putLong(ExerciseDetailFragment.ARG_EXERCISE_ID, row.exerciseId);
            args.putString(ExerciseDetailFragment.ARG_EXERCISE_NAME, row.exerciseName);
            Nav.navigate(this, R.id.action_program_to_exerciseDetail, args);
        }, day -> {
            Bundle args = new Bundle();
            args.putLong(DayEditFragment.ARG_DAY_ID, day.dayId);
            args.putString(DayEditFragment.ARG_DAY_NAME, day.name);
            Nav.navigate(this, R.id.action_program_to_dayEdit, args);
        });
        binding.recyclerProgram.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerProgram.setAdapter(adapter);

        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            boolean hasProgram = !state.days.isEmpty();
            binding.groupProgram.setVisibility(hasProgram ? View.VISIBLE : View.GONE);
            binding.groupEmpty.setVisibility(hasProgram ? View.GONE : View.VISIBLE);
            adapter.submit(state.days, state.nextIndex);
        });
        viewModel.getTargets().observe(getViewLifecycleOwner(), adapter::setTargets);
        viewModel.getProgram().observe(getViewLifecycleOwner(), program -> {
            if (program != null) binding.textProgramName.setText(program.name);
        });
        viewModel.getProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile != null) {
                binding.textProgramDays.setText(getString(R.string.program_days_per_week,
                        profile.weeklyDaysEstimate));
            }
        });

        // Programı varken yeni program: düzenlemeler taşınmayacağı için önce onay
        binding.buttonNewProgram.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_replace_program_title)
                .setMessage(R.string.dialog_replace_program_message)
                .setNegativeButton(R.string.button_cancel, null)
                .setPositiveButton(R.string.button_continue, (d, w) ->
                        Nav.navigate(this, R.id.action_program_to_programSetup))
                .show());
        binding.buttonCreateProgram.setOnClickListener(v ->
                Nav.navigate(this, R.id.action_program_to_programSetup));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
