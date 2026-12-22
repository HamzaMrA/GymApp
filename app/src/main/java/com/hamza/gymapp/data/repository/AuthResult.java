package com.hamza.gymapp.data.repository;

/** Giriş/kayıt işleminin sonucu. */
public final class AuthResult {

    public enum Status {
        SUCCESS,
        /** Kayıt: bu e-postayla hesap zaten var */
        EMAIL_TAKEN,
        /** Giriş: e-posta veya şifre hatalı (hangisi olduğu söylenmez) */
        INVALID_CREDENTIALS,
        /** Beklenmeyen hata */
        ERROR
    }

    public final Status status;

    /** Başarılıysa kullanıcının id'si, değilse -1 */
    public final long userId;

    /** Kullanıcının profili var mı (yoksa giriş sonrası profil kurulumu açılır) */
    public final boolean hasProfile;

    private AuthResult(Status status, long userId, boolean hasProfile) {
        this.status = status;
        this.userId = userId;
        this.hasProfile = hasProfile;
    }

    public static AuthResult success(long userId, boolean hasProfile) {
        return new AuthResult(Status.SUCCESS, userId, hasProfile);
    }

    public static AuthResult failure(Status status) {
        return new AuthResult(status, -1L, false);
    }
}
