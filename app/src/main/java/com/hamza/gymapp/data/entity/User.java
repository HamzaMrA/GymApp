package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Kullanıcı hesabı. Şifrenin kendisi saklanmaz; tuzlu PBKDF2 özeti saklanır.
 * E-posta benzersizdir (aynı e-postayla ikinci hesap açılamaz).
 */
@Entity(tableName = "users", indices = {@Index(value = "email", unique = true)})
public class User {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** Küçük harfe çevrilmiş e-posta (giriş anahtarı) */
    @NonNull
    public String email = "";

    /** Ekranda gösterilen ad */
    @NonNull
    public String name = "";

    /** Şifrenin PBKDF2 özeti (Base64) */
    @NonNull
    public String passwordHash = "";

    /** Kullanıcıya özel rastgele tuz (Base64) */
    @NonNull
    public String salt = "";

    /** Özet hesaplanırken kullanılan tur sayısı (ileride artırılabilsin diye saklanır) */
    public int iterations;

    /** Kayıt zamanı (epoch milisaniye) */
    public long createdAt;
}
