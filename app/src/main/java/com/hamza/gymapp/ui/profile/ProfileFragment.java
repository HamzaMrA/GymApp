package com.hamza.gymapp.ui.profile;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.MainActivity;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.data.session.UserSettings;
import com.hamza.gymapp.databinding.FragmentProfileBinding;
import com.hamza.gymapp.ui.ArrayLabels;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;

import java.time.Year;

/** Profil sekmesi: bilgileri gösterir; düzenleme, dinlenme uyarısı ayarı ve çıkış buradan yapılır. */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProfileViewModel viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            binding.textName.setText(user.name);
            binding.textEmail.setText(user.email);
        });
        viewModel.getProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile != null) bindProfile(profile);
        });

        binding.buttonEditProfile.setOnClickListener(v ->
                Nav.navigate(this, R.id.action_profile_to_profileForm));
        binding.buttonNutrition.setOnClickListener(v -> Nav.navigate(this, R.id.action_profile_to_nutrition));
        binding.buttonReminders.setOnClickListener(v ->
                Nav.navigate(this, R.id.action_profile_to_reminders));
        binding.buttonLogout.setOnClickListener(v -> ((MainActivity) requireActivity()).logout());

        // Dinlenme hedefi uyarıları: değer önce yazılır, sonra dinleyici bağlanır (açılışta kayıt yapılmaz)
        UserSettings settings = new UserSettings(requireContext(), new SessionManager(requireContext()).getUserId());
        binding.switchRestWarnings.setChecked(settings.isRestWarningsEnabled());
        binding.switchRestWarnings.setOnCheckedChangeListener((button, checked) ->
                settings.setRestWarningsEnabled(checked));
    }

    /** Profil değerlerini Türkçe etiketlerle tabloya yazar. */
    private void bindProfile(Profile p) {
        Context c = requireContext();
        binding.valueAge.setText(getString(R.string.value_age, Year.now().getValue() - p.birthYear));
        binding.valueSex.setText(ArrayLabels.of(c, R.array.sex_labels, p.sex.ordinal()));
        binding.valueHeight.setText(getString(R.string.value_height, p.heightCm));
        binding.valueWeight.setText(FormUtils.formatKg(p.weightKg));
        binding.valueExperience.setText(ArrayLabels.of(c, R.array.experience_labels, p.experience.ordinal()));
        binding.valueDays.setText(ArrayLabels.of(c, R.array.weekly_days_labels,
                p.weeklyDaysEstimate - Constants.MIN_WEEKLY_DAYS));
        binding.valueGoal.setText(ArrayLabels.of(c, R.array.goal_labels, p.goal.ordinal()));
        binding.valueFocus.setText(ArrayLabels.of(c, R.array.focus_labels, p.focus.ordinal()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
