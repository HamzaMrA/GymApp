package com.hamza.gymapp.ui.program;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.databinding.FragmentProgramSetupBinding;
import com.hamza.gymapp.logic.program.ProgramAdvisor;
import com.hamza.gymapp.ui.ArrayLabels;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;

import java.util.List;
import java.util.Locale;

/**
 * "Program tercihi": gün sayısı ve antrenman biçimi birbirinden bağımsız seçilir.
 * Altta öneri ve uyarılar görünür ama hiçbir seçim engellenmez.
 */
public class ProgramSetupFragment extends Fragment {

    public static final String ARG_IS_SETUP = "isSetup";

    private FragmentProgramSetupBinding binding;
    private ProgramSetupViewModel viewModel;
    private boolean isSetup;
    /** Profil yüklenene kadar varsayılan */
    private Experience experience = Experience.BEGINNER;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProgramSetupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        isSetup = getArguments() != null && getArguments().getBoolean(ARG_IS_SETUP, false);
        viewModel = new ViewModelProvider(this).get(ProgramSetupViewModel.class);

        binding.textTitle.setVisibility(isSetup ? View.VISIBLE : View.GONE);
        FormUtils.setupSpinner(binding.spinnerDays, R.array.weekly_days_labels);
        FormUtils.setupSpinner(binding.spinnerSplit, R.array.split_labels);

        AdapterView.OnItemSelectedListener adviceUpdater = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                updateAdvice();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        binding.spinnerDays.setOnItemSelectedListener(adviceUpdater);
        binding.spinnerSplit.setOnItemSelectedListener(adviceUpdater);

        boolean restored = savedInstanceState != null;
        viewModel.getProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile == null) return;
            experience = profile.experience;
            // İlk açılışta: profildeki gün sayısı + o güne önerilen biçim seçili gelir
            if (!restored && viewModel.markDefaultsApplied()) {
                int days = Math.max(Constants.MIN_WEEKLY_DAYS,
                        Math.min(Constants.MAX_WEEKLY_DAYS, profile.weeklyDaysEstimate));
                binding.spinnerDays.setSelection(days - Constants.MIN_WEEKLY_DAYS);
                binding.spinnerSplit.setSelection(ProgramAdvisor.recommendedSplit(days).ordinal());
            }
            updateAdvice();
        });

        binding.buttonContinue.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putInt(KnownLiftsFragment.ARG_WEEKLY_DAYS, selectedDays());
            args.putInt(KnownLiftsFragment.ARG_SPLIT, binding.spinnerSplit.getSelectedItemPosition());
            args.putBoolean(KnownLiftsFragment.ARG_IS_SETUP, isSetup);
            Nav.navigate(this, R.id.action_programSetup_to_knownLifts, args);
        });
    }

    private int selectedDays() {
        return Constants.MIN_WEEKLY_DAYS + binding.spinnerDays.getSelectedItemPosition();
    }

    /** Öneri satırını ve uyarıları seçime göre yeniden yazar. */
    private void updateAdvice() {
        if (binding == null) return;
        int days = selectedDays();
        SplitType split = SplitType.values()[binding.spinnerSplit.getSelectedItemPosition()];

        int[] range = ProgramAdvisor.recommendedDayRange(experience);
        SplitType recommended = ProgramAdvisor.recommendedSplit(days);
        binding.textRecommendation.setText(getString(R.string.advice_recommendation,
                ArrayLabels.of(requireContext(), R.array.experience_labels, experience.ordinal()),
                range[0], range[1], days,
                ArrayLabels.of(requireContext(), R.array.split_labels, recommended.ordinal())));

        List<ProgramAdvisor.Warning> warnings = ProgramAdvisor.warnings(experience, days, split);
        StringBuilder text = new StringBuilder();
        for (ProgramAdvisor.Warning warning : warnings) {
            if (text.length() > 0) text.append('\n');
            text.append("• ").append(warningText(warning, days, split));
        }
        binding.textWarnings.setText(text);
        binding.cardWarnings.setVisibility(warnings.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private String warningText(ProgramAdvisor.Warning warning, int days, SplitType split) {
        switch (warning) {
            case DAYS_ABOVE_RANGE:
                return getString(R.string.warning_days_above);
            case DAYS_BELOW_RANGE:
                return getString(R.string.warning_days_below);
            case NO_REST_DAY:
                return getString(R.string.warning_no_rest_day);
            case TOO_FEW_DAYS:
                return getString(R.string.warning_too_few_days);
            case LOW_FREQUENCY:
                double frequency = ProgramAdvisor.weeklyFrequencyPerMuscle(split, days);
                String formatted = frequency == Math.rint(frequency)
                        ? String.valueOf((long) frequency)
                        : String.format(Locale.getDefault(), "%.1f", frequency);
                return getString(R.string.warning_low_frequency, formatted);
            case FULL_BODY_TOO_OFTEN:
            default:
                return getString(R.string.warning_full_body_too_often);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
