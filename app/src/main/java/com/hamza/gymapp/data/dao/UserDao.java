package com.hamza.gymapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.hamza.gymapp.data.entity.User;

/** Kullanıcı tablosu sorguları. */
@Dao
public interface UserDao {

    /** Yeni kullanıcı ekler, oluşan id'yi döndürür. E-posta zaten varsa hata fırlatır. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(User user);

    /** E-postaya göre kullanıcı bulur; yoksa null. Arka plan thread'inde çağrılmalı. */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    /** E-postaya göre kullanıcıyı siler; profili, programları ve antrenmanları CASCADE ile silinir. */
    @Query("DELETE FROM users WHERE email = :email")
    int deleteByEmail(String email);

    /** Kullanıcıyı LiveData olarak izler. */
    @Query("SELECT * FROM users WHERE id = :id")
    LiveData<User> observeById(long id);
}
