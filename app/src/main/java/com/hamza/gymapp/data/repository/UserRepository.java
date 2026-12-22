package com.hamza.gymapp.data.repository;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.dao.ProfileDao;
import com.hamza.gymapp.data.dao.UserDao;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.User;
import com.hamza.gymapp.util.PasswordHasher;

import java.util.concurrent.ExecutorService;

/** Kullanıcı verisine erişim: kayıt, giriş ve kullanıcı bilgisi. */
public class UserRepository {

    private static final String TAG = "UserRepository";

    /** İşlem bitince arka plan thread'inden çağrılır. */
    public interface Callback {
        void onComplete(AuthResult result);
    }

    private final UserDao userDao;
    private final ProfileDao profileDao;
    private final ExecutorService executor;

    public UserRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        userDao = db.userDao();
        profileDao = db.profileDao();
        executor = AppDatabase.databaseExecutor;
    }

    /**
     * Yeni hesap açar. E-posta ve şifre önceden doğrulanmış olmalı (Validator).
     * Şifre özetleme yavaş olduğu için tamamı arka planda çalışır.
     */
    public void register(String name, String email, String password, Callback callback) {
        executor.execute(() -> {
            try {
                if (userDao.findByEmail(email) != null) {
                    callback.onComplete(AuthResult.failure(AuthResult.Status.EMAIL_TAKEN));
                    return;
                }
                long id = insertUserSync(name, email, password);
                // Yeni hesabın profili yok; kayıttan sonra profil kurulumu açılır
                callback.onComplete(AuthResult.success(id, false));
            } catch (SQLiteConstraintException e) {
                // Eşzamanlı iki kayıt denemesinde benzersiz e-posta kısıtı devreye girer
                callback.onComplete(AuthResult.failure(AuthResult.Status.EMAIL_TAKEN));
            } catch (RuntimeException e) {
                Log.e(TAG, "Kayıt hatası", e);
                callback.onComplete(AuthResult.failure(AuthResult.Status.ERROR));
            }
        });
    }

    /**
     * Kullanıcıyı ekler (şifre tuzlanıp PBKDF2 ile özetlenir), id'sini döndürür. Arka plan
     * thread'inde çağrılır; e-posta zaten varsa SQLiteConstraintException fırlatır.
     */
    long insertUserSync(String name, String email, String password) {
        User user = new User();
        user.name = name;
        user.email = email;
        user.salt = PasswordHasher.newSalt();
        user.iterations = Constants.PBKDF2_ITERATIONS;
        user.passwordHash = PasswordHasher.hash(password, user.salt, user.iterations);
        user.createdAt = System.currentTimeMillis();
        return userDao.insert(user);
    }

    /** E-posta + şifre ile giriş. Hata mesajı hangisinin yanlış olduğunu söylemez (güvenlik). */
    public void login(String email, String password, Callback callback) {
        executor.execute(() -> {
            try {
                User user = userDao.findByEmail(email);
                if (user == null || !PasswordHasher.verify(password, user.salt, user.iterations, user.passwordHash)) {
                    callback.onComplete(AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS));
                    return;
                }
                boolean hasProfile = profileDao.findByUserId(user.id) != null;
                callback.onComplete(AuthResult.success(user.id, hasProfile));
            } catch (RuntimeException e) {
                Log.e(TAG, "Giriş hatası", e);
                callback.onComplete(AuthResult.failure(AuthResult.Status.ERROR));
            }
        });
    }

    /** Kullanıcıyı LiveData olarak izler. */
    public LiveData<User> observeUser(long userId) {
        return userDao.observeById(userId);
    }
}
