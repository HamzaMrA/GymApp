package com.hamza.gymapp.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.repository.AuthResult;
import com.hamza.gymapp.databinding.FragmentRegisterBinding;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.util.Validator;

/** Kayıt ekranı: ad, e-posta, şifre ve şifre tekrarı doğrulanır, sonra hesap açılır. */
public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private RegisterViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        // Şifre kuralı alanın altında baştan gösterilir
        binding.layoutPassword.setHelperText(getString(R.string.helper_password, Constants.PASSWORD_MIN_LENGTH));

        binding.buttonRegister.setOnClickListener(v -> attemptRegister());
        binding.editPasswordConfirm.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });
        // Girişe dönüş: bu ekran geri yığınından çıkarılır
        binding.buttonGoLogin.setOnClickListener(v ->
                Nav.back(this, R.id.registerFragment));

        viewModel.getLoading().observe(getViewLifecycleOwner(), this::showLoading);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::handleResult);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        FormUtils.clearErrorOnType(binding.layoutName);
        FormUtils.clearErrorOnType(binding.layoutEmail);
        FormUtils.clearErrorOnType(binding.layoutPassword);
        FormUtils.clearErrorOnType(binding.layoutPasswordConfirm);
    }

    private void attemptRegister() {
        String name = FormUtils.textOf(binding.editName).trim();
        String email = Validator.normalizeEmail(FormUtils.textOf(binding.editEmail));
        String password = FormUtils.textOf(binding.editPassword);
        String confirm = FormUtils.textOf(binding.editPasswordConfirm);

        // Tüm alanlar kontrol edilir, hatalar aynı anda görünür
        boolean hasError = FormUtils.showError(binding.layoutName, Validator.checkName(name))
                | FormUtils.showError(binding.layoutEmail, Validator.checkEmail(email))
                | FormUtils.showError(binding.layoutPassword, Validator.checkNewPassword(password))
                | FormUtils.showError(binding.layoutPasswordConfirm,
                Validator.checkPasswordConfirm(password, confirm));
        if (hasError) return;

        FormUtils.hideKeyboard(this);
        viewModel.register(name, email, password);
    }

    private void showLoading(boolean loading) {
        binding.progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonRegister.setEnabled(!loading);
        binding.buttonGoLogin.setEnabled(!loading);
    }

    private void handleResult(AuthResult result) {
        if (result == null) return;
        switch (result.status) {
            case SUCCESS:
                // Yeni hesap: profil kurulumu açılır (geri tuşu kayıt formuna dönmez)
                Nav.navigate(this, R.id.action_register_to_profileForm);
                return;
            case EMAIL_TAKEN:
                binding.layoutEmail.setError(getString(R.string.error_email_taken));
                break;
            default:
                binding.layoutPasswordConfirm.setError(getString(R.string.error_generic));
                break;
        }
        viewModel.consumeResult();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
