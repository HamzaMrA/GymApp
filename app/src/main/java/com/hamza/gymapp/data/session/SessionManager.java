package com.hamza.gymapp.data.session;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Oturum bilgisi: giriş yapan kullanıcının id'si SharedPreferences'ta tutulur; uygulama yeniden
 * açıldığında oturum sürer.
 */
public class SessionManager {

    private static final String PREFS_NAME = "session";
    private static final String KEY_USER_ID = "user_id";
    private static final long NO_USER = -1L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Giriş başarılı olunca kullanıcıyı kaydeder. */
    public void login(long userId) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply();
    }

    /** Çıkış: kayıtlı kullanıcıyı siler. */
    public void logout() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, NO_USER);
    }

    public boolean isLoggedIn() {
        return getUserId() != NO_USER;
    }
}
