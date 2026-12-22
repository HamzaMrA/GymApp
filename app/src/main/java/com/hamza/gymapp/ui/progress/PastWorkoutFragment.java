package com.hamza.gymapp.ui.progress;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.hamza.gymapp.R;
import com.hamza.gymapp.databinding.FragmentPastWorkoutBinding;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.program.ProgramDays;
import com.hamza.gymapp.ui.workout.WorkoutFragment;
import com.hamza.gymapp.util.Validator;

import java.util.ArrayList;
import java.util.List;

/**
 * Geçmiş antrenman ekleme: tarih + gün seçilir, sonra antrenman ekranı kayıt modunda açılır.
 * Gelecek tarih takvimde seçilemez; ayrıca kaydederken de doğrulanır.
 */
public class PastWorkoutFragment extends Fragment {

    private static final String TAG_DATE_PICKER = "date_picker";
    private static final long MILLIS_PER_DAY = 86_400_000L;

    private FragmentPastWorkoutBinding binding;
    private PastWorkoutViewModel viewModel;
    /** Spinner sırasıyla gün kimlikleri; son eleman null = serbest antrenman */
    private final List<Long> dayIds = new ArrayList<>();
    private boolean hasInProgress;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPastWorkoutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PastWorkoutViewModel.class);
        showSelectedDate();

        binding.editDate.setOnClickListener(v -> openDatePicker());
        // Döndürmeden sonra açık takvim yeniden oluşur; seçim dinleyicisi tekrar bağlanır
        Fragment existing = getChildFragmentManager().findFragmentByTag(TAG_DATE_PICKER);
        if (existing instanceof MaterialDatePicker) listenTo(castPicker(existing));

        viewModel.getDays().observe(getViewLifecycleOwner(), this::bindDays);
        viewModel.getInProgress().observe(getViewLifecycleOwner(), item -> {
            hasInProgress = item != null;
            binding.textInProgress.setVisibility(hasInProgress ? View.VISIBLE : View.GONE);
            binding.buttonContinue.setEnabled(!hasInProgress);
        });
        viewModel.getStarting().observe(getViewLifecycleOwner(), starting -> {
            binding.progressStart.setVisibility(starting ? View.VISIBLE : View.GONE);
            binding.buttonContinue.setEnabled(!starting && !hasInProgress);
        });
        viewModel.getCreated().observe(getViewLifecycleOwner(), this::handleCreated);
        binding.buttonContinue.setOnClickListener(v -> attemptCreate());
    }

    @SuppressWarnings("unchecked")
    private static MaterialDatePicker<Long> castPicker(Fragment fragment) {
        return (MaterialDatePicker<Long>) fragment;
    }

    private void openDatePicker() {
        if (getChildFragmentManager().findFragmentByTag(TAG_DATE_PICKER) != null) return;
        long today = MaterialDatePicker.todayInUtcMilliseconds();
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(today)
                .setValidator(DateValidatorPointBackward.now())
                .build();
        Long selected = viewModel.getSelectedDate();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_date)
                .setCalendarConstraints(constraints)
                .setSelection(selected != null ? selected * MILLIS_PER_DAY : today)
                .build();
        listenTo(picker);
        picker.show(getChildFragmentManager(), TAG_DATE_PICKER);
    }

    private void listenTo(MaterialDatePicker<Long> picker) {
        // Takvim seçimi UTC gece yarısı (milisaniye) döndürür → gün numarası
        picker.addOnPositiveButtonClickListener(selection -> {
            viewModel.setSelectedDate(selection / MILLIS_PER_DAY);
            showSelectedDate();
        });
    }

    private void showSelectedDate() {
        if (binding == null) return;
        Long date = viewModel.getSelectedDate();
        binding.editDate.setText(date != null ? DateFormats.full(date) : "");
        if (date != null) binding.layoutDate.setError(null);
    }

    private void bindDays(List<ProgramDays.DayGroup> days) {
        int selected = binding.spinnerDay.getSelectedItemPosition();
        dayIds.clear();
        List<String> labels = new ArrayList<>();
        for (ProgramDays.DayGroup day : days) {
            dayIds.add(day.dayId);
            labels.add(day.name);
        }
        dayIds.add(null);
        labels.add(getString(R.string.workout_free));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerDay.setAdapter(adapter);
        if (selected >= 0 && selected < labels.size()) binding.spinnerDay.setSelection(selected);
    }

    private void attemptCreate() {
        Long date = viewModel.getSelectedDate();
        Validator.Error error = Validator.checkPastDate(date, DateFormats.today());
        binding.layoutDate.setError(FormUtils.messageFor(requireContext(), error));
        if (error != Validator.Error.NONE || hasInProgress || dayIds.isEmpty()) return;
        int position = binding.spinnerDay.getSelectedItemPosition();
        Long dayId = position >= 0 && position < dayIds.size() ? dayIds.get(position) : null;
        viewModel.create(dayId, date);
    }

    private void handleCreated(@Nullable Long workoutId) {
        if (workoutId == null) return;
        viewModel.consumeCreated();
        if (workoutId < 0) {
            Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
            return;
        }
        Bundle args = new Bundle();
        args.putLong(WorkoutFragment.ARG_WORKOUT_ID, workoutId);
        Nav.navigate(this, R.id.action_pastWorkout_to_workout, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
