package com.hamza.gymapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Şifre özetleme testleri. Testler hızlı bitsin diye düşük tur sayısı kullanılır. */
public class PasswordHasherTest {

    private static final int TEST_ITERATIONS = 1_000;

    @Test
    public void sameInput_sameHash() {
        String salt = PasswordHasher.newSalt();
        assertEquals(PasswordHasher.hash("gizli123", salt, TEST_ITERATIONS),
                PasswordHasher.hash("gizli123", salt, TEST_ITERATIONS));
    }

    @Test
    public void verify_correctPassword_true() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("gizli123", salt, TEST_ITERATIONS);
        assertTrue(PasswordHasher.verify("gizli123", salt, TEST_ITERATIONS, hash));
    }

    @Test
    public void verify_wrongPassword_false() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("gizli123", salt, TEST_ITERATIONS);
        assertFalse(PasswordHasher.verify("gizli124", salt, TEST_ITERATIONS, hash));
    }

    @Test
    public void samePassword_differentSalt_differentHash() {
        // Aynı şifreyi kullanan iki kullanıcının özeti farklı olmalı
        String hashA = PasswordHasher.hash("gizli123", PasswordHasher.newSalt(), TEST_ITERATIONS);
        String hashB = PasswordHasher.hash("gizli123", PasswordHasher.newSalt(), TEST_ITERATIONS);
        assertNotEquals(hashA, hashB);
    }
}
