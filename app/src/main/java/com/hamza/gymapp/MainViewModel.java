package com.hamza.gymapp;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.User;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.repository.UserRepository;

/**
 * Ana ekranın denetimleri: kullanıcı hâlâ var mı, profili var mı?
 * (Profil kurulumu yarıda kalmışsa kullanıcı kuruluma geri gönderilir.)
 */
public class MainViewModel extends AndroidViewModel {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private LiveData<User> user;
    private LiveData<Profile> profile;

    public MainViewModel(@NonNull Application application) {
        super(application);
        userRepository = new UserRepository(application);
        profileRepository = new ProfileRepository(application);
    }

    /** Sorgu bir kez oluşturulur, döndürmede tekrar oluşturulmaz. */
    public LiveData<User> getUser(long userId) {
        if (user == null) user = userRepository.observeUser(userId);
        return user;
    }

    public LiveData<Profile> getProfile(long userId) {
        if (profile == null) profile = profileRepository.observeProfile(userId);
        return profile;
    }
}
