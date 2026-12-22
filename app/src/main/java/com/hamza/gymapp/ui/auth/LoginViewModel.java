package com.hamza.gymapp.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.data.repository.AuthResult;
import com.hamza.gymapp.data.repository.DemoRepository;
import com.hamza.gymapp.data.repository.UserRepository;
import com.hamza.gymapp.data.session.SessionManager;

/** Giriş ekranının durumu; yükleniyor bilgisi ve sonuç ekran döndürmede korunur. */
public class LoginViewModel extends AndroidViewModel {

    private final UserRepository repository;
    private final SessionManager session;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<AuthResult> result = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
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

    /** Girişi başlatır. Sonuç arka plandan postValue ile ana thread'e iletilir. */
    public void login(String email, String password) {
        // İşlem sürerken ikinci tıklama yok sayılır
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);
        repository.login(email, password, authResult -> {
            if (authResult.status == AuthResult.Status.SUCCESS) {
                session.login(authResult.userId);
            }
            loading.postValue(false);
            result.postValue(authResult);
        });
    }

    /**
     * Demo hesabı (yalnızca debug): 8 haftalık örnek veriyle yeniden oluşturulur ve oturum
     * açılır. Profili hazır olduğu için doğrudan ana ekrana geçilir.
     */
    public void loginDemo() {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);
        new DemoRepository(getApplication()).recreate(userId -> {
            if (userId != null) session.login(userId);
            loading.postValue(false);
            result.postValue(userId != null
                    ? AuthResult.success(userId, true)
                    : AuthResult.failure(AuthResult.Status.ERROR));
        });
    }

    /** Sonuç ekranda gösterildi; geri dönünce veya döndürmede tekrar gösterilmesin. */
    public void consumeResult() {
        result.setValue(null);
    }
}
