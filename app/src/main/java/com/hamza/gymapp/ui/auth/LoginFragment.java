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

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.repository.AuthResult;
import com.hamza.gymapp.data.repository.DemoRepository;
import com.hamza.gymapp.databinding.FragmentLoginBinding;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;
import com.hamza.gymapp.util.Validator;

/** Giriş ekranı: e-posta + şifre doğrulanır, sonra ViewModel üzerinden giriş yapılır. */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        binding.buttonLogin.setOnClickListener(v -> attemptLogin());
        // Klavyedeki "Bitti" tuşu da giriş yapar
        binding.editPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
        binding.buttonGoRegister.setOnClickListener(v ->
                Nav.navigate(this, R.id.action_login_to_register));

        // Demo hesabı butonu yalnızca debug derlemesinde görünür
        boolean demo = DemoRepository.isAvailable(requireContext());
        binding.buttonDemo.setVisibility(demo ? View.VISIBLE : View.GONE);
        binding.textDemoInfo.setVisibility(demo ? View.VISIBLE : View.GONE);
        binding.buttonDemo.setOnClickListener(v -> {
            FormUtils.hideKeyboard(this);
            viewModel.loginDemo();
        });

        // Gözlem görünümün yaşam döngüsüne bağlıdır
        viewModel.getLoading().observe(getViewLifecycleOwner(), this::showLoading);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::handleResult);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Dinleyiciler metin geri yüklendikten sonra eklenir (geri yüklenen hata mesajı korunur)
        FormUtils.clearErrorOnType(binding.layoutEmail);
        FormUtils.clearErrorOnType(binding.layoutPassword);
    }

    /** Alanları doğrular; hata yoksa girişi başlatır. */
    private void attemptLogin() {
        String email = Validator.normalizeEmail(FormUtils.textOf(binding.editEmail));
        String password = FormUtils.textOf(binding.editPassword);

        // Kısa devresiz |: iki alan da doğrulanır, hatalar birlikte görünür
        boolean hasError = FormUtils.showError(binding.layoutEmail, Validator.checkEmail(email))
                | FormUtils.showError(binding.layoutPassword, Validator.checkLoginPassword(password));
        if (hasError) return;

        FormUtils.hideKeyboard(this);
        viewModel.login(email, password);
    }

    private void showLoading(boolean loading) {
        binding.progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonLogin.setEnabled(!loading);
        binding.buttonGoRegister.setEnabled(!loading);
        binding.buttonDemo.setEnabled(!loading);
    }

    private void handleResult(AuthResult result) {
        if (result == null) return;
        switch (result.status) {
            case SUCCESS:
                if (result.hasProfile) {
                    ((AuthActivity) requireActivity()).openMain();
                } else {
                    // Profili olmayan kullanıcı profil kurulumuna gider
                    Nav.navigate(this, R.id.action_login_to_profileForm);
                }
                return;
            case INVALID_CREDENTIALS:
                binding.layoutPassword.setError(getString(R.string.error_invalid_credentials));
                break;
            default:
                binding.layoutPassword.setError(getString(R.string.error_generic));
                break;
        }
        viewModel.consumeResult();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Görünüm yok olunca binding bırakılır (Fragment görünümden uzun yaşayabilir)
        binding = null;
    }
}
