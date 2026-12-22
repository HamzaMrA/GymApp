package com.hamza.gymapp.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.repository.AuthResult;
import com.hamza.gymapp.data.repository.UserRepository;
import com.hamza.gymapp.data.session.SessionManager;

/** Kayıt ekranının durumu (LoginViewModel ile aynı yapı). */
public class RegisterViewModel extends AndroidViewModel {

    private final UserRepository repository;
    private final SessionManager session;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<AuthResult> result = new MutableLiveData<>();

    public RegisterViewModel(@NonNull Application application) {
        super(application);
        repository = new UserRepository(application);
        session = new SessionManager(application);
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<AuthResult> getResult() {
        return result;
    }

    /** Kaydı başlatır; başarılıysa kullanıcı doğrudan giriş yapmış sayılır. */
    public void register(String name, String email, String password) {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);
        repository.register(name, email, password, authResult -> {
            if (authResult.status == AuthResult.Status.SUCCESS) {
                session.login(authResult.userId);
            }
            loading.postValue(false);
            result.postValue(authResult);
        });
    }

    public void consumeResult() {
        result.setValue(null);
    }
}
