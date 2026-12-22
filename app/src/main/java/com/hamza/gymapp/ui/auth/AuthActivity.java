package com.hamza.gymapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.hamza.gymapp.MainActivity;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.databinding.ActivityAuthBinding;
import com.hamza.gymapp.ui.profile.ProfileFormFragment;

/**
 * Uygulamanın açılış ekranı. Oturum açıksa hemen ana ekrana geçer;
 * değilse giriş → kayıt → profil kurulumu akışını (auth_graph.xml) gösterir.
 */
public class AuthActivity extends AppCompatActivity {

    /** Ana ekran "profil yok" görürse bu bayrakla geri gönderir: doğrudan profil kurulumu açılır */
    public static final String EXTRA_PROFILE_SETUP = "profile_setup";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean profileSetup = getIntent().getBooleanExtra(EXTRA_PROFILE_SETUP, false);

        // Oturum açıksa form gösterilmeden ana ekrana geçilir
        if (new SessionManager(this).isLoggedIn() && !profileSetup) {
            openMain();
            return;
        }

        EdgeToEdge.enable(this);
        ActivityAuthBinding binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Sistem çubukları ve klavye kadar iç boşluk: klavye açılınca form kaydırılabilir kalır
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Yarıda kalmış profil kurulumu: giriş atlanır, form açılır (döndürmede tekrar açılmaz)
        if (profileSetup && savedInstanceState == null) {
            NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                    .findFragmentById(R.id.navHostAuth);
            NavController navController = navHost.getNavController();
            Bundle args = new Bundle();
            args.putBoolean(ProfileFormFragment.ARG_IS_SETUP, true);
            navController.navigate(R.id.profileFormFragment, args,
                    new NavOptions.Builder().setPopUpTo(R.id.auth_graph, true).build());
        }
    }

    /**
     * Ana ekrana geçer ve bu ekranı kapatır (geri tuşu girişe dönmez). Ana ekran zaten açıksa
     * yenisi oluşturulmaz; açık olan alt ekran (devam eden antrenman gibi) korunur.
     */
    public void openMain() {
        Intent intent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
