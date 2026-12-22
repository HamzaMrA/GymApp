package com.hamza.gymapp.ui.nutrition;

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

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.repository.BodyRepository;
import com.hamza.gymapp.databinding.FragmentBodyEntryBinding;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.util.Validator;

/**
 * Kilo/ölçü kaydı ekleme ve düzenleme. Alanlar isteğe bağlı; dolu alan aralık dışındaysa veya
 * hiçbir alan dolu değilse kaydedilmez. Gelecek tarih seçilemez; aynı güne ikinci kayıt eklenmez.
 */
public class BodyEntryFragment extends Fragment {

    public static final String ARG_ENTRY_ID = "entryId";
    public static final String ARG_TITLE = "title";
    private static final String TAG_DATE_PICKER = "body_date_picker";
    private static final long MILLIS_PER_DAY = 86_400_000L;

    private FragmentBodyEntryBinding binding;
    private BodyEntryViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBodyEntryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BodyEntryViewModel.class);
        long id = getArguments() != null ? getArguments().getLong(ARG_ENTRY_ID, 0) : 0;
        viewModel.init(id);

        showSelectedDate();
        binding.editDate.setOnClickListener(v -> openDatePicker());
        Fragment existing = getChildFragmentManager().findFragmentByTag(TAG_DATE_PICKER);
        if (existing instanceof MaterialDatePicker) listenTo(castPicker(existing));

        for (TextInputLayout layout : new TextInputLayout[]{binding.layoutWeight, binding.layoutWaist,
                binding.layoutChest, binding.layoutArm}) {
            FormUtils.clearErrorOnType(layout);
        }
        binding.buttonDelete.setVisibility(viewModel.isEditing() ? View.VISIBLE : View.GONE);
        binding.buttonSave.setOnClickListener(v -> attemptSave());
        binding.buttonDelete.setOnClickListener(v -> confirmDelete());

        viewModel.getLoaded().observe(getViewLifecycleOwner(), this::fill);
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), this::handleSaved);
        viewModel.getDeleted().observe(getViewLifecycleOwner(), ok -> {
            if (ok == null) return;
            Toast.makeText(requireContext(), ok ? R.string.body_entry_deleted : R.string.error_generic,
                    Toast.LENGTH_SHORT).show();
            if (ok) NavHostFragment.findNavController(this).navigateUp();
        });
    }

    /** Düzenlenecek kaydın değerleri alanlara bir kez yazılır */
    private void fill(@Nullable BodyEntry entry) {
        if (entry == null || viewModel.isFormFilled()) return;
        viewModel.markFormFilled();
        showSelectedDate();
        binding.editWeight.setText(entry.weightKg != null ? FormUtils.formatNumber(entry.weightKg) : "");
        binding.editWaist.setText(entry.waistCm != null ? FormUtils.formatNumber(entry.waistCm) : "");
        binding.editChest.setText(entry.chestCm != null ? FormUtils.formatNumber(entry.chestCm) : "");
        binding.editArm.setText(entry.armCm != null ? FormUtils.formatNumber(entry.armCm) : "");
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
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_date)
                .setCalendarConstraints(constraints)
                .setSelection(viewModel.getSelectedDate() * MILLIS_PER_DAY)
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
        binding.editDate.setText(DateFormats.full(viewModel.getSelectedDate()));
        binding.layoutDate.setError(null);
    }

    /** Boş alan geçerli (null); dolu alan sayı ve aralık kontrolünden geçer. Hata varsa NaN döner. */
    private Double readOptional(TextInputLayout layout, double min, double max) {
        String raw = layout.getEditText() != null ? FormUtils.textOf(layout.getEditText()) : "";
        if (raw.trim().isEmpty()) {
            layout.setError(null);
            return null;
        }
        Validator.Error error = Validator.checkDecimalInRange(raw, min, max);
        if (FormUtils.showError(layout, error, min, max)) return Double.NaN;
        return Validator.parseDecimal(raw);
    }

    private void attemptSave() {
        binding.textFormError.setVisibility(View.GONE);
        Validator.Error dateError = Validator.checkPastDate(viewModel.getSelectedDate(), DateFormats.today());
        boolean invalid = FormUtils.showError(binding.layoutDate, dateError);
        Double weight = readOptional(binding.layoutWeight, Constants.WEIGHT_MIN_KG, Constants.WEIGHT_MAX_KG);
        Double waist = readOptional(binding.layoutWaist, Constants.WAIST_MIN_CM, Constants.WAIST_MAX_CM);
        Double chest = readOptional(binding.layoutChest, Constants.CHEST_MIN_CM, Constants.CHEST_MAX_CM);
        Double arm = readOptional(binding.layoutArm, Constants.ARM_MIN_CM, Constants.ARM_MAX_CM);
        for (Double value : new Double[]{weight, waist, chest, arm}) {
            if (value != null && value.isNaN()) invalid = true;
        }
        if (invalid) return;
        if (weight == null && waist == null && chest == null && arm == null) {
            showFormError(R.string.body_entry_empty_error);
            return;
        }
        FormUtils.hideKeyboard(this);
        binding.buttonSave.setEnabled(false);
        viewModel.save(weight, waist, chest, arm);
    }

    private void handleSaved(@Nullable BodyRepository.SaveResult result) {
        if (result == null) return;
        viewModel.consumeSaveResult();
        binding.buttonSave.setEnabled(true);
        switch (result) {
            case SAVED:
                Toast.makeText(requireContext(), R.string.body_entry_saved, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                break;
            case DUPLICATE_DATE:
                showFormError(R.string.body_entry_duplicate_error);
                break;
            default:
                showFormError(R.string.error_generic);
        }
    }

    private void showFormError(int message) {
        binding.textFormError.setText(message);
        binding.textFormError.setVisibility(View.VISIBLE);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_entry_title)
                .setMessage(R.string.dialog_delete_entry_message)
                .setNegativeButton(R.string.button_cancel, null)
                .setPositiveButton(R.string.button_delete, (d, w) -> viewModel.delete())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
