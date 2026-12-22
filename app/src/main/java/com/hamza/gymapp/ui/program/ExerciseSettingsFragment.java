package com.hamza.gymapp.ui.program;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.ProgramExercise;
import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.data.repository.ProgramRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.databinding.FragmentExerciseSettingsBinding;
import com.hamza.gymapp.logic.program.ProgramEditor;
import com.hamza.gymapp.logic.workout.RestTimer;
import com.hamza.gymapp.ui.ArrayLabels;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.ui.exercises.ExercisesFragment;
import com.hamza.gymapp.util.Validator;

import java.util.ArrayList;
import java.util.List;

/**
 * Program hareketinin ayarları: stil, set sayısı, alt sınır, artış adımı, dinlenme hedefi ve
 * hareketi değiştirme.
 * Kaydet'e basılana kadar hiçbir şey veritabanına yazılmaz.
 */
public class ExerciseSettingsFragment extends Fragment {

    public static final String ARG_PROGRAM_EXERCISE_ID = "programExerciseId";

    private FragmentExerciseSettingsBinding binding;
    private ExerciseSettingsViewModel viewModel;
    /** Profil'deki "Dinlenme hedefi uyarıları" anahtarı (kapalıysa bilgi notu gösterilir) */
    private boolean warningsEnabled = true;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExerciseSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ExerciseSettingsViewModel.class);
        viewModel.init(requireArguments().getLong(ARG_PROGRAM_EXERCISE_ID));

        setupStyleSpinner();
        setupRestSpinner();
        warningsEnabled = new UserSettings(requireContext(),
                new SessionManager(requireContext()).getUserId()).isRestWarningsEnabled();

        viewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null) return;
            binding.groupForm.setVisibility(View.VISIBLE);
            if (viewModel.markPrefilled()) fillForm(settings.row);
            bindExercise();
        });
        viewModel.getChoice().observe(getViewLifecycleOwner(), choice -> {
            if (choice == null) return;
            // Yeni hareketin artış adımı bir kez yazılır; sonra kullanıcı değiştirebilir
            if (viewModel.takeChoiceToApply()) {
                binding.editIncrement.setText(FormUtils.formatNumber(choice.defaultIncrementKg));
            }
            bindExercise();
        });
        viewModel.getLoadFailed().observe(getViewLifecycleOwner(), failed -> {
            if (!Boolean.TRUE.equals(failed)) return;
            Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
            Nav.back(this, R.id.exerciseSettingsFragment);
        });
        viewModel.getSaving().observe(getViewLifecycleOwner(), saving ->
                binding.buttonSave.setEnabled(!Boolean.TRUE.equals(saving)));
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), this::handleSaveResult);

        binding.buttonChange.setOnClickListener(v -> openPicker());
        binding.buttonSave.setOnClickListener(v -> attemptSave());

        // Seçicinin döndürdüğü hareket (taslak olarak; Kaydet'e kadar yazılmaz)
        SavedStateHandle handle = NavHostFragment.findNavController(this)
                .getBackStackEntry(R.id.exerciseSettingsFragment).getSavedStateHandle();
        handle.<Long>getLiveData(ExercisesFragment.RESULT_PICKED_EXERCISE)
                .observe(getViewLifecycleOwner(), exerciseId -> {
                    if (exerciseId == null) return;
                    handle.set(ExercisesFragment.RESULT_PICKED_EXERCISE, null);
                    viewModel.pick(exerciseId);
                });
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Metin geri yüklendikten sonra eklenir (bkz. LoginFragment)
        FormUtils.clearErrorOnType(binding.layoutSetCount);
        FormUtils.clearErrorOnType(binding.layoutLowerBound);
        FormUtils.clearErrorOnType(binding.layoutIncrement);
        FormUtils.clearErrorOnType(binding.layoutRestSeconds);
    }

    /** Dinlenme hedefi seçeneği değişince özel süre alanı ve açıklama güncellenir. */
    private void setupRestSpinner() {
        FormUtils.setupSpinner(binding.spinnerRest, R.array.rest_mode_labels);
        binding.layoutRestSeconds.setHelperText(getString(R.string.helper_rest_seconds,
                Constants.REST_SECONDS_MIN, Constants.REST_SECONDS_MAX));
        binding.spinnerRest.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                updateRestInfo();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private ProgramEditor.RestMode selectedRestMode() {
        return ProgramEditor.RestMode.values()[binding.spinnerRest.getSelectedItemPosition()];
    }

    /** Seçilen dinlenme hedefinin açıklaması (stil varsayılanında seçili stilin süresi) */
    private void updateRestInfo() {
        ProgramEditor.RestMode mode = selectedRestMode();
        binding.layoutRestSeconds.setVisibility(mode == ProgramEditor.RestMode.CUSTOM ? View.VISIBLE : View.GONE);
        String info;
        if (!warningsEnabled) {
            info = getString(R.string.rest_info_warnings_off);
        } else if (mode == ProgramEditor.RestMode.STYLE_DEFAULT) {
            TrainingStyle style = selectedStyle();
            info = getString(R.string.rest_info_default,
                    ArrayLabels.of(requireContext(), R.array.style_labels, style.ordinal()),
                    RestTimer.clock(style.defaultRestSeconds));
        } else if (mode == ProgramEditor.RestMode.CUSTOM) {
            info = getString(R.string.rest_info_custom);
        } else {
            info = getString(R.string.rest_info_none);
        }
        binding.textRestInfo.setText(info);
    }

    /** Stil listesi: "Hacim (6–12 tekrar)" gibi; sıra TrainingStyle sırasıyla aynı. */
    private void setupStyleSpinner() {
        List<String> labels = new ArrayList<>();
        for (TrainingStyle style : TrainingStyle.values()) {
            labels.add(getString(R.string.style_option,
                    ArrayLabels.of(requireContext(), R.array.style_labels, style.ordinal()),
                    style.defaultLowerBound(), style.upperThreshold));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerStyle.setAdapter(adapter);
        binding.spinnerStyle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                onStyleSelected(TrainingStyle.values()[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /**
     * Stil değişince açıklamalar güncellenir. Kullanıcı Ağır set'e geçerse set sayısı 2 önerilir
     * (değiştirilebilir). Form doldurulmadan önceki ve döndürmedeki seçimler değişiklik sayılmaz.
     */
    private void onStyleSelected(TrainingStyle style) {
        if (!viewModel.isPrefilled()) return;
        TrainingStyle previous = viewModel.getSelectedStyle();
        viewModel.setSelectedStyle(style);
        if (previous != null && previous != style && style == TrainingStyle.HEAVY) {
            binding.editSetCount.setText(String.valueOf(ProgramEditor.HEAVY_STYLE_SETS));
        }
        updateHelpers();
    }

    /** Kayıtlı ayarları forma yazar (bir kez). */
    private void fillForm(ProgramExercise row) {
        viewModel.setSelectedStyle(row.style);
        binding.spinnerStyle.setSelection(row.style.ordinal());
        binding.editSetCount.setText(String.valueOf(row.setCount));
        binding.editLowerBound.setText(row.lowerBoundOverride != null ? String.valueOf(row.lowerBoundOverride) : "");
        binding.editIncrement.setText(FormUtils.formatNumber(row.incrementKg));
        binding.spinnerRest.setSelection(ProgramEditor.restMode(row.restSecondsOverride).ordinal());
        binding.editRestSeconds.setText(row.restSecondsOverride != null && row.restSecondsOverride > 0
                ? String.valueOf(row.restSecondsOverride) : "");
    }

    /** Hareket adı (değiştirildiyse yenisi) ve "değişti" notu */
    private void bindExercise() {
        ProgramRepository.ExerciseSettings settings = viewModel.getSettings().getValue();
        if (settings == null) return;
        ProgramRepository.ExerciseChoice choice = viewModel.getChoice().getValue();
        boolean changed = choice != null && choice.exerciseId != settings.row.exerciseId;
        binding.textExerciseName.setText(changed ? choice.name : settings.exerciseName);
        binding.textChanged.setVisibility(changed ? View.VISIBLE : View.GONE);
        updateHelpers();
    }

    /** Alt sınır ve artış alanlarının altındaki açıklamalar seçili stile göre */
    private void updateHelpers() {
        TrainingStyle style = selectedStyle();
        binding.layoutLowerBound.setHelperText(getString(R.string.helper_lower_bound, style.defaultLowerBound()));
        binding.layoutIncrement.setHelperText(isBodyweight()
                ? getString(R.string.helper_increment_bodyweight)
                : getString(R.string.helper_increment, style.upperThreshold));
        updateRestInfo();
    }

    private TrainingStyle selectedStyle() {
        return TrainingStyle.values()[binding.spinnerStyle.getSelectedItemPosition()];
    }

    private boolean isBodyweight() {
        ProgramRepository.ExerciseChoice choice = viewModel.getChoice().getValue();
        if (choice != null) return choice.bodyweight;
        ProgramRepository.ExerciseSettings settings = viewModel.getSettings().getValue();
        return settings != null && settings.bodyweight;
    }

    /** Hareketler ekranı seçim modunda; bu günde zaten olan diğer hareketler seçilemez. */
    private void openPicker() {
        ProgramRepository.ExerciseSettings settings = viewModel.getSettings().getValue();
        if (settings == null) return;
        List<Long> others = new ArrayList<>(settings.dayExerciseIds);
        others.remove(settings.row.exerciseId);
        long[] excluded = new long[others.size()];
        for (int i = 0; i < others.size(); i++) excluded[i] = others.get(i);
        Bundle args = new Bundle();
        args.putLongArray(ExercisesFragment.ARG_EXCLUDED_IDS, excluded);
        Nav.navigate(this, R.id.action_exerciseSettings_to_picker, args);
    }

    /** Alanları doğrular; hata yoksa kaydeder. */
    private void attemptSave() {
        TrainingStyle style = selectedStyle();
        String setsRaw = FormUtils.textOf(binding.editSetCount);
        String lowerRaw = FormUtils.textOf(binding.editLowerBound);
        String incrementRaw = FormUtils.textOf(binding.editIncrement);
        ProgramEditor.RestMode restMode = selectedRestMode();
        String restRaw = FormUtils.textOf(binding.editRestSeconds);

        boolean hasError = FormUtils.showError(binding.layoutSetCount, ProgramEditor.checkSetCount(setsRaw),
                Constants.PROGRAM_SETS_MIN, Constants.PROGRAM_SETS_MAX)
                | FormUtils.showError(binding.layoutLowerBound, ProgramEditor.checkLowerBound(lowerRaw, style),
                Constants.LOWER_BOUND_MIN, style.upperThreshold)
                | FormUtils.showError(binding.layoutIncrement, ProgramEditor.checkIncrement(incrementRaw),
                Constants.INCREMENT_MIN_KG, Constants.INCREMENT_MAX_KG);
        if (restMode == ProgramEditor.RestMode.CUSTOM) {
            hasError |= FormUtils.showError(binding.layoutRestSeconds, ProgramEditor.checkRestSeconds(restRaw),
                    Constants.REST_SECONDS_MIN, Constants.REST_SECONDS_MAX);
        }
        if (hasError) return;

        ProgramRepository.SettingsInput input = new ProgramRepository.SettingsInput();
        input.exerciseId = viewModel.currentExerciseId();
        input.setCount = Integer.parseInt(setsRaw.trim());
        input.style = style;
        input.lowerBoundOverride = ProgramEditor.lowerBoundOverride(lowerRaw, style);
        input.incrementKg = Validator.parseDecimal(incrementRaw);
        input.restSecondsOverride = ProgramEditor.restSecondsOverride(restMode, restRaw);
        FormUtils.hideKeyboard(this);
        viewModel.save(input);
    }

    private void handleSaveResult(@Nullable ProgramRepository.EditResult result) {
        if (result == null) return;
        viewModel.consumeSaveResult();
        switch (result) {
            case OK:
                Nav.back(this, R.id.exerciseSettingsFragment);
                break;
            case DUPLICATE:
                Toast.makeText(requireContext(), R.string.error_duplicate_exercise, Toast.LENGTH_LONG).show();
                break;
            default:
                Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
                break;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
