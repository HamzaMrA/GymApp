package com.hamza.gymapp.ui.progress;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.databinding.FragmentProgressBinding;
import com.hamza.gymapp.logic.records.WeeklyProgress;
import com.hamza.gymapp.logic.report.WeeklyReport;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.workout.WorkoutFormat;
import com.hamza.gymapp.ui.workout.WorkoutFragment;

import java.time.LocalDate;
import java.util.List;

/** İlerleme sekmesi: "Bu hafta" kartı (→ haftalık rapor), geçmiş antrenmanlar (en yeni önce), sonradan antrenman ekleme. */
public class ProgressFragment extends Fragment {

    private FragmentProgressBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProgressBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProgressViewModel viewModel = new ViewModelProvider(this).get(ProgressViewModel.class);

        HistoryAdapter adapter = new HistoryAdapter(item -> {
            Bundle args = new Bundle();
            args.putLong(WorkoutFragment.ARG_WORKOUT_ID, item.id);
            Nav.navigate(this, R.id.action_progress_to_workout, args);
        });
        binding.recyclerHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerHistory.addItemDecoration(
                new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        binding.recyclerHistory.setAdapter(adapter);

        LiveData<List<WorkoutListItem>> history = viewModel.getHistory();
        history.observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.textEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getScores().observe(getViewLifecycleOwner(), adapter::setScores);
        binding.buttonAddPast.setOnClickListener(v -> Nav.navigate(this, R.id.action_progress_to_pastWorkout));
        binding.cardThisWeek.setOnClickListener(v -> Nav.navigate(this, R.id.action_progress_to_weeklyReport));
        viewModel.getReport().observe(getViewLifecycleOwner(), this::bindThisWeek);
    }

    /** "2/4 gün · 28 set · 10.702 kg" ve seri */
    private void bindThisWeek(WeeklyReport.Data data) {
        LocalDate today = LocalDate.now();
        WeeklyReport.Week week = WeeklyReport.week(data, WeeklyProgress.weekStart(today));
        String volume = WorkoutFormat.volume(week.volumeKg);
        binding.textThisWeek.setText(data.weeklyTarget > 0
                ? getString(R.string.report_this_week_line_target, week.trainingDays, data.weeklyTarget, week.sets, volume)
                : getString(R.string.report_this_week_line, week.trainingDays, week.sets, volume));
        if (data.weeklyTarget <= 0) {
            binding.textStreak.setVisibility(View.GONE);
            return;
        }
        int streak = WeeklyReport.streak(data, today);
        binding.textStreak.setVisibility(View.VISIBLE);
        binding.textStreak.setText(streak > 0
                ? getString(R.string.report_streak, streak, data.weeklyTarget)
                : getString(R.string.report_streak_none, data.weeklyTarget));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
