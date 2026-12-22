package com.hamza.gymapp.ui.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.Goal;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.Sex;
import com.hamza.gymapp.databinding.FragmentProfileFormBinding;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.util.Validator;

import java.time.Year;

/**
 * Profil formu (kişi bilgileri). İki yerde kullanılır:
 * - Kurulum (isSetup = true): kayıttan sonra, AuthActivity içinde; ardından "Program tercihi" açılır.
 * - Düzenleme (isSetup = false): Profil sekmesinden, MainActivity içinde.
 * Gün sayısı ve antrenman biçimi burada değil, "Program tercihi" ekranında seçilir.
 */
public class ProfileFormFragment extends Fragment {

    /** Gezinme argümanı (auth_graph.xml ve main_graph.xml'de tanımlı) */
    public static final String ARG_IS_SETUP = "isSetup";

    private FragmentProfileFormBinding binding;
    private ProfileFormViewModel viewModel;
    private boolean isSetup;
    private AlertDialog newProgramDialog;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        isSetup = getArguments() != null && getArguments().getBoolean(ARG_IS_SETUP, false);
        viewModel = new ViewModelProvider(this).get(ProfileFormViewModel.class);

        // Kurulumda başlık formun içinde; düzenlemede üst çubukta (toolbar) zaten yazıyor
        binding.textTitle.setVisibility(isSetup ? View.VISIBLE : View.GONE);
        binding.textSubtitle.setVisibility(isSetup ? View.VISIBLE : View.GONE);
        binding.buttonSave.setText(isSetup ? R.string.button_continue : R.string.button_save);

        // Açılır listeler (Spinner): etiketler arrays.xml'den, sıra enum sırasıyla aynı
        FormUtils.setupSpinner(binding.spinnerExperience, R.array.experience_labels);
        FormUtils.setupSpinner(binding.spinnerGoal, R.array.goal_labels);
        FormUtils.setupSpinner(binding.spinnerFocus, R.array.focus_labels);

        binding.radioGroupSex.setOnCheckedChangeListener((group, checkedId) ->
                binding.textSexError.setVisibility(View.GONE));
        binding.buttonSave.setOnClickListener(v -> attemptSave());

        viewModel.getSaving().observe(getViewLifecycleOwner(), this::showSaving);
        viewModel.getSaved().observe(getViewLifecycleOwner(), this::handleSaved);
        viewModel.getAskNewProgram().observe(getViewLifecycleOwner(), this::showNewProgramDialog);

        // Düzenlemede kayıtlı profille formu bir kez doldur
        if (!isSetup) {
            viewModel.getExistingProfile().observe(getViewLifecycleOwner(), profile -> {
                if (profile != null && viewModel.markPrefilled()) fillForm(profile);
            });
        }
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Metin geri yüklendikten sonra eklenir (bkz. LoginFragment)
        FormUtils.clearErrorOnType(binding.layoutAge);
        FormUtils.clearErrorOnType(binding.layoutHeight);
        FormUtils.clearErrorOnType(binding.layoutWeight);
        binding.editAge.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateAgeWarning();
            }
        });
        updateAgeWarning();
    }

    /** 18 yaş altı uyarısı: engellemez, sadece bilgi verir. */
    private void updateAgeWarning() {
        if (binding == null) return;
        boolean minor = false;
        try {
            int age = Integer.parseInt(FormUtils.textOf(binding.editAge).trim());
            minor = age >= Constants.AGE_MIN && age < Constants.ADULT_AGE;
        } catch (NumberFormatException ignored) {
            // Henüz sayı yazılmadı
        }
        binding.layoutAge.setHelperText(minor ? getString(R.string.warning_under_18) : null);
    }

    /** Düzenleme: kayıtlı değerleri alanlara yazar. */
    private void fillForm(Profile profile) {
        binding.editAge.setText(String.valueOf(Year.now().getValue() - profile.birthYear));
        binding.radioGroupSex.check(profile.sex == Sex.MALE ? R.id.radioMale : R.id.radioFemale);
        binding.editHeight.setText(String.valueOf(profile.heightCm));
        // 72.0 → "72", 72.5 → "72,5" (cihaz diline göre; alan virgülü de kabul eder)
        binding.editWeight.setText(FormUtils.formatNumber(profile.weightKg));
        binding.spinnerExperience.setSelection(profile.experience.ordinal());
        binding.spinnerGoal.setSelection(profile.goal.ordinal());
        binding.spinnerFocus.setSelection(profile.focus.ordinal());
    }

    /** Alanları doğrular; hata yoksa profili kaydeder. */
    private void attemptSave() {
        String ageRaw = FormUtils.textOf(binding.editAge);
        String heightRaw = FormUtils.textOf(binding.editHeight);
        String weightRaw = FormUtils.textOf(binding.editWeight);

        boolean hasError = FormUtils.showError(binding.layoutAge,
                Validator.checkIntInRange(ageRaw, Constants.AGE_MIN, Constants.AGE_MAX),
                Constants.AGE_MIN, Constants.AGE_MAX)
                | FormUtils.showError(binding.layoutHeight,
                Validator.checkIntInRange(heightRaw, Constants.HEIGHT_MIN_CM, Constants.HEIGHT_MAX_CM),
                Constants.HEIGHT_MIN_CM, Constants.HEIGHT_MAX_CM)
                | FormUtils.showError(binding.layoutWeight,
                Validator.checkDecimalInRange(weightRaw, Constants.WEIGHT_MIN_KG, Constants.WEIGHT_MAX_KG),
                Constants.WEIGHT_MIN_KG, Constants.WEIGHT_MAX_KG);

        int checkedSex = binding.radioGroupSex.getCheckedRadioButtonId();
        boolean sexMissing = checkedSex == View.NO_ID;
        binding.textSexError.setVisibility(sexMissing ? View.VISIBLE : View.GONE);
        if (hasError || sexMissing) return;

        Profile profile = new Profile();
        profile.userId = viewModel.getUserId();
        // Yaş yerine doğum yılı saklanır (yaş her yıl değişir)
        profile.birthYear = Year.now().getValue() - Integer.parseInt(ageRaw.trim());
        profile.sex = checkedSex == R.id.radioMale ? Sex.MALE : Sex.FEMALE;
        profile.heightCm = Integer.parseInt(heightRaw.trim());
        profile.weightKg = Validator.parseDecimal(weightRaw);
        profile.experience = Experience.values()[binding.spinnerExperience.getSelectedItemPosition()];
        profile.goal = Goal.values()[binding.spinnerGoal.getSelectedItemPosition()];
        profile.focus = Focus.values()[binding.spinnerFocus.getSelectedItemPosition()];

        // Bu formda olmayan alanlar düzenlemede korunur; kurulumda varsayılan alır
        // (gün sayısı "Program tercihi" ekranında seçilir)
        Profile existing = isSetup ? null : viewModel.getExistingProfile().getValue();
        if (existing != null) {
            profile.weeklyDaysEstimate = existing.weeklyDaysEstimate;
            profile.preferredDaysMask = existing.preferredDaysMask;
            profile.inactivityReminderDays = existing.inactivityReminderDays;
        } else {
            profile.weeklyDaysEstimate = Constants.DEFAULT_WEEKLY_DAYS;
        }

        // Program deneyime ve odağa göre üretilir; bunlar değiştiyse kayıttan sonra yeni program önerilir
        boolean programAffected = existing != null
                && (existing.experience != profile.experience || existing.focus != profile.focus);

        FormUtils.hideKeyboard(this);
        viewModel.save(profile, programAffected);
    }

    private void showSaving(boolean saving) {
        binding.progressSave.setVisibility(saving ? View.VISIBLE : View.GONE);
        binding.buttonSave.setEnabled(!saving);
    }

    private void handleSaved(Boolean success) {
        if (success == null) return;
        viewModel.consumeSaved();
        if (!success) {
            Toast.makeText(requireContext(), R.string.error_generic, Toast.LENGTH_LONG).show();
            return;
        }
        if (isSetup) {
            // Kurulumun sonraki adımı: gün sayısı ve antrenman biçimi
            Nav.navigate(this, R.id.action_profileForm_to_programSetup);
        } else if (!Boolean.TRUE.equals(viewModel.getAskNewProgram().getValue())) {
            closeEdit();
        }
        // Aksi hâlde "yeni program?" sorusu gösterilir (showNewProgramDialog)
    }

    /** Deneyim/odak değiştiyse yeni program önerisi. Soru ViewModel'de tutulur, döndürmede yeniden gösterilir. */
    private void showNewProgramDialog(Boolean ask) {
        if (!Boolean.TRUE.equals(ask) || (newProgramDialog != null && newProgramDialog.isShowing())) return;
        newProgramDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_new_program_title)
                .setMessage(R.string.dialog_new_program_message)
                .setCancelable(false)
                .setPositiveButton(R.string.dialog_new_program_yes, (dialog, which) -> {
                    viewModel.consumeAskNewProgram();
                    Nav.navigate(this, R.id.action_profileForm_to_programSetup);
                })
                .setNegativeButton(R.string.dialog_new_program_no, (dialog, which) -> {
                    viewModel.consumeAskNewProgram();
                    closeEdit();
                })
                .show();
    }

    private void closeEdit() {
        Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
        NavHostFragment.findNavController(this).popBackStack();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Ekran yok olurken açık pencere sızmasın; soru ViewModel'de durduğu için yeniden gösterilir
        if (newProgramDialog != null) newProgramDialog.dismiss();
        newProgramDialog = null;
        binding = null;
    }
}
