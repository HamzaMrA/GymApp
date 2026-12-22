package com.hamza.gymapp.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.User;
import com.hamza.gymapp.data.repository.ProfileRepository;
import com.hamza.gymapp.data.repository.UserRepository;
import com.hamza.gymapp.data.session.SessionManager;

/** Profil sekmesinin verisi: kullanıcı (ad, e-posta) + profil. */
public class ProfileViewModel extends AndroidViewModel {

    private final LiveData<User> user;
    private final LiveData<Profile> profile;

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        long userId = new SessionManager(application).getUserId();
        user = new UserRepository(application).observeUser(userId);
        profile = new ProfileRepository(application).observeProfile(userId);
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Profile> getProfile() {
        return profile;
    }
}
