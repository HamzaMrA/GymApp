package com.hamza.gymapp.ui.reminders;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.databinding.FragmentRemindersBinding;
import com.hamza.gymapp.logic.reminder.ReminderRules;
import com.hamza.gymapp.rest.RestNotifications;
import com.hamza.gymapp.ui.FormUtils;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hatırlatıcılar ekranı: tercih edilen günler (çipler), saat (saat seçici), gün seçilmezse
 * "X gündür antrenman yok" eşiği ve Pazartesi raporu bildirimi. Değişiklikler anında kaydedilir.
 * Bildirim izni yoksa üstte uyarı ve izin isteme / ayarları açma butonu gösterilir.
 */
public class RemindersFragment extends Fragment {

    /** Spinner sırasıyla "antrenman yok" eşikleri (0 = kapalı) */
    private static final int[] INACTIVITY_DAYS = {0, 2, 3, 4, 5, 7};
    private static final String TAG_TIME_PICKER = "reminderTime";

    private FragmentRemindersBinding binding;
    private RemindersViewModel viewModel;
    private final List<Chip> dayChips = new ArrayList<>();
    /** Ekran profilden doldurulurken kaydetme tetiklenmesin */
    private boolean fillingFromProfile;
    private boolean bound;
    /** Son kaydedilen değerler: aynı değer tekrar kaydedilmez (Spinner ilk yerleşimde de seçim bildirir) */
    private int savedMask;
    private int savedInactivity;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> bindPermission());

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRemindersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RemindersViewModel.class);
        bound = false;

        String[] labels = getResources().getStringArray(R.array.day_short_labels);
        dayChips.clear();
        for (String label : labels) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_day_chip, binding.chipDays, false);
            chip.setText(label);
            chip.setOnCheckedChangeListener((button, checked) -> saveDays());
            binding.chipDays.addView(chip);
            dayChips.add(chip);
        }
        FormUtils.setupSpinner(binding.spinnerInactivity, R.array.inactivity_labels);
        binding.spinnerInactivity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                saveDays();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        bindTime(viewModel.getReminderMinutes());
        binding.buttonTime.setOnClickListener(v -> showTimePicker());
        // Döndürmeden sonra açık kalan saat seçicinin dinleyicisi yeniden bağlanır
        MaterialTimePicker open = (MaterialTimePicker) getChildFragmentManager().findFragmentByTag(TAG_TIME_PICKER);
        if (open != null) listenTo(open);

        binding.switchWeekly.setChecked(viewModel.isWeeklyReportEnabled());
        binding.switchWeekly.setOnCheckedChangeListener((button, checked) -> viewModel.setWeeklyReportEnabled(checked));
        binding.buttonPermission.setOnClickListener(v -> requestPermission());

        viewModel.getProfile().observe(getViewLifecycleOwner(), this::bindProfile);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Ayarlardan izin verilip dönülmüş olabilir
        bindPermission();
    }

    /** Profil ilk geldiğinde çipler ve eşik doldurulur (sonraki güncellemeler ekrandan geldiği için atlanır) */
    private void bindProfile(@Nullable Profile profile) {
        if (profile == null || bound) return;
        bound = true;
        fillingFromProfile = true;
        DayOfWeek[] days = DayOfWeek.values();
        for (int i = 0; i < dayChips.size(); i++) {
            dayChips.get(i).setChecked(ReminderRules.isSelected(profile.preferredDaysMask, days[i]));
        }
        binding.spinnerInactivity.setSelection(indexOf(profile.inactivityReminderDays), false);
        fillingFromProfile = false;
        savedMask = profile.preferredDaysMask;
        savedInactivity = profile.inactivityReminderDays;
        bindInactivityState(profile.preferredDaysMask);
    }

    private void saveDays() {
        if (fillingFromProfile || !bound) return;
        int mask = currentMask();
        int inactivity = INACTIVITY_DAYS[binding.spinnerInactivity.getSelectedItemPosition()];
        bindInactivityState(mask);
        if (mask == savedMask && inactivity == savedInactivity) return;
        savedMask = mask;
        savedInactivity = inactivity;
        viewModel.saveDays(mask, inactivity);
    }

    /** Gün seçildiyse "antrenman yok" uyarısı kullanılmaz: seçim pasif, açıklama görünür */
    private void bindInactivityState(int mask) {
        binding.spinnerInactivity.setEnabled(mask == 0);
        binding.textInactivityNote.setVisibility(mask != 0 ? View.VISIBLE : View.GONE);
    }

    private int currentMask() {
        int mask = 0;
        DayOfWeek[] days = DayOfWeek.values();
        for (int i = 0; i < dayChips.size(); i++) {
            if (dayChips.get(i).isChecked()) mask |= ReminderRules.bitOf(days[i]);
        }
        return mask;
    }

    private static int indexOf(int inactivityDays) {
        for (int i = 0; i < INACTIVITY_DAYS.length; i++) {
            if (INACTIVITY_DAYS[i] == inactivityDays) return i;
        }
        return 0;
    }

    private void bindTime(int minutes) {
        binding.buttonTime.setText(String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60));
    }

    private void showTimePicker() {
        int minutes = viewModel.getReminderMinutes();
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                // Kadran: klavye açılıp ekranı kapatmaz (kullanıcı simgeden klavyeye geçebilir)
                .setInputMode(MaterialTimePicker.INPUT_MODE_CLOCK)
                .setHour(minutes / 60)
                .setMinute(minutes % 60)
                .setTitleText(R.string.reminders_time_picker_title)
                .build();
        listenTo(picker);
        picker.show(getChildFragmentManager(), TAG_TIME_PICKER);
    }

    private void listenTo(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(v -> {
            int minutes = picker.getHour() * 60 + picker.getMinute();
            viewModel.saveTime(minutes);
            if (binding != null) bindTime(minutes);
        });
    }

    /** İzin yoksa uyarı görünür */
    private void bindPermission() {
        if (binding == null) return;
        binding.groupPermission.setVisibility(RestNotifications.canPost(requireContext()) ? View.GONE : View.VISIBLE);
    }

    /**
     * Android 13+ ve henüz sorulmadıysa (veya açıklama gösterilebiliyorsa) izin istenir; kalıcı
     * reddedildiyse ya da bildirimler sistemden kapatıldıysa uygulamanın bildirim ayarları açılır.
     */
    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && requireContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
                && (!viewModel.wasPermissionAsked()
                || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            viewModel.markPermissionAsked();
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
        startActivity(settings);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        dayChips.clear();
    }
}
