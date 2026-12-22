package com.hamza.gymapp.ui.program;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.databinding.FragmentKnownLiftsBinding;
import com.hamza.gymapp.logic.program.KnownLift;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.auth.AuthActivity;
import com.hamza.gymapp.ui.ArrayLabels;
import com.hamza.gymapp.util.Validator;

import java.util.HashMap;
import java.util.Map;

/**
 * Bilinen kaldırışlar (isteğe bağlı): beş ana harekette son yapılan bir set girilir,
 * başlangıç ağırlıkları buna göre hesaplanır. Atlanırsa ağırlıklar ilk antrenmanda girilir.
 */
public class KnownLiftsFragment extends Fragment {

    public static final String ARG_WEEKLY_DAYS = "weeklyDays";
    public static final String ARG_SPLIT = "split";
    public static final String ARG_IS_SETUP = "isSetup";

    /** Ekrandaki bir satır: hareket anahtarı + ağırlık ve tekrar alanları */
    private static final class Row {
        final String key;
        final TextInputLayout layoutKg;
        final TextInputEditText editKg;
        final TextInputLayout layoutReps;
        final TextInputEditText editReps;

        Row(String key, TextInputLayout layoutKg, TextInputEditText editKg,
            TextInputLayout layoutReps, TextInputEditText editReps) {
            this.key = key;
            this.layoutKg = layoutKg;
            this.editKg = editKg;
            this.layoutReps = layoutReps;
            this.editReps = editReps;
        }
    }

    private FragmentKnownLiftsBinding binding;
    private KnownLiftsViewModel viewModel;
    private Row[] rows;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentKnownLiftsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(KnownLiftsViewModel.class);

        // Anahtarlar assets/seed/exercises.json'daki "mainLift" hareketleriyle aynı
        rows = new Row[]{
                new Row("squat", binding.layoutSquatKg, binding.editSquatKg, binding.layoutSquatReps, binding.editSquatReps),
                new Row("bench_press", binding.layoutBenchKg, binding.editBenchKg, binding.layoutBenchReps, binding.editBenchReps),
                new Row("deadlift", binding.layoutDeadliftKg, binding.editDeadliftKg, binding.layoutDeadliftReps, binding.editDeadliftReps),
                new Row("overhead_press", binding.layoutOhpKg, binding.editOhpKg, binding.layoutOhpReps, binding.editOhpReps),
                new Row("barbell_row", binding.layoutRowKg, binding.editRowKg, binding.layoutRowReps, binding.editRowReps)
        };

        binding.textTitle.setVisibility(
                requireArguments().getBoolean(ARG_IS_SETUP, false) ? View.VISIBLE : View.GONE);

        binding.buttonCreate.setOnClickListener(v -> {
            Map<String, KnownLift> lifts = readLifts();
            if (lifts != null) create(lifts);
        });
        binding.buttonSkip.setOnClickListener(v -> create(new HashMap<>()));

        viewModel.getCreating().observe(getViewLifecycleOwner(), this::showCreating);
        viewModel.getCreated().observe(getViewLifecycleOwner(), this::handleCreated);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        for (Row row : rows) {
            FormUtils.clearErrorOnType(row.layoutKg);
            FormUtils.clearErrorOnType(row.layoutReps);
        }
    }

    /**
     * Alanları doğrular. Satır ya tamamen boş ya tamamen dolu olmalı.
     * @return girilen setler; hata varsa null
     */
    @Nullable
    private Map<String, KnownLift> readLifts() {
        Map<String, KnownLift> lifts = new HashMap<>();
        boolean hasError = false;
        for (Row row : rows) {
            String kg = FormUtils.textOf(row.editKg).trim();
            String reps = FormUtils.textOf(row.editReps).trim();
            row.layoutKg.setError(null);
            row.layoutReps.setError(null);
            if (kg.isEmpty() && reps.isEmpty()) continue; // bu hareket bilinmiyor

            boolean rowError = FormUtils.showError(row.layoutKg,
                    Validator.checkDecimalInRange(kg, Constants.KNOWN_LIFT_MIN_KG, Constants.KNOWN_LIFT_MAX_KG),
                    Constants.KNOWN_LIFT_MIN_KG, Constants.KNOWN_LIFT_MAX_KG)
                    | FormUtils.showError(row.layoutReps,
                    Validator.checkIntInRange(reps, 1, Constants.KNOWN_LIFT_MAX_REPS),
                    1, Constants.KNOWN_LIFT_MAX_REPS);
            if (rowError) {
                hasError = true;
                continue;
            }
            lifts.put(row.key, new KnownLift(Validator.parseDecimal(kg), Integer.parseInt(reps)));
        }
        return hasError ? null : lifts;
    }

    private void create(Map<String, KnownLift> lifts) {
        Bundle args = requireArguments();
        int weeklyDays = args.getInt(ARG_WEEKLY_DAYS, Constants.DEFAULT_WEEKLY_DAYS);
        SplitType split = SplitType.values()[args.getInt(ARG_SPLIT, 0)];
        // Program adı = biçimin adı (Full Body, Upper/Lower ...)
        String name = ArrayLabels.of(requireContext(), R.array.split_labels, split.ordinal());
        FormUtils.hideKeyboard(this);
        viewModel.createProgram(weeklyDays, split, name, lifts);
    }

    private void showCreating(boolean creating) {
        binding.progressCreate.setVisibility(creating ? View.VISIBLE : View.GONE);
        binding.buttonCreate.setEnabled(!creating);
        binding.buttonSkip.setEnabled(!creating);
    }

    private void handleCreated(Boolean success) {
        if (success == null) return;
        viewModel.consumeCreated();
        if (!success) {
            Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
            return;
        }
        if (requireArguments().getBoolean(ARG_IS_SETUP, false)) {
            // Kurulum bitti: ana ekrana geçilir
            ((AuthActivity) requireActivity()).openMain();
        } else {
            Toast.makeText(requireContext(), R.string.program_created, Toast.LENGTH_SHORT).show();
            // Program tercihi ekranı da kapatılır, açıldığı yere (Program sekmesi / Ana sayfa)
            // dönülür
            NavHostFragment.findNavController(this).popBackStack(R.id.programSetupFragment, true);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
