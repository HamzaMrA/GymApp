package com.hamza.gymapp.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Şifre özetleme (PBKDF2-HMAC-SHA256). Android'e bağımlı değildir, birim testleri vardır.
 *
 * Şifre düz metin olarak saklanmaz: her kullanıcı için rastgele tuz üretilir ve şifre tuzla
 * birlikte çok turlu özetlenir. Aynı şifreyi kullanan iki kullanıcının özeti farklıdır; özetten
 * şifreyi geri bulmak maliyetlidir.
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Yeni rastgele tuz üretir (Base64 metin). */
    public static String newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /** Şifrenin özetini hesaplar (Base64 metin). Yavaş bir işlemdir: arka planda çağrılmalı. */
    public static String hash(String password, String saltBase64, int iterations) {
        byte[] salt = Base64.getDecoder().decode(saltBase64);
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            byte[] key = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(key);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 kullanılamıyor", e);
        } finally {
            // Şifrenin bellekteki kopyası temizlenir
            spec.clearPassword();
        }
    }

    /**
     * Girilen şifre kayıtlı özetle eşleşiyor mu?
     * Karşılaştırma sabit sürelidir: süre farkından ipucu sızmaz.
     */
    public static boolean verify(String password, String saltBase64, int iterations, String expectedHashBase64) {
        byte[] actual = Base64.getDecoder().decode(hash(password, saltBase64, iterations));
        byte[] expected = Base64.getDecoder().decode(expectedHashBase64);
        return MessageDigest.isEqual(actual, expected);
    }
}
