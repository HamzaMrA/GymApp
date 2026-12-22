package com.hamza.gymapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.hamza.gymapp.data.repository.LibraryRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.reminder.ReminderNotifications;
import com.hamza.gymapp.reminder.ReminderScheduler;
import com.hamza.gymapp.rest.RestTimerManager;
import com.hamza.gymapp.databinding.ActivityMainBinding;
import com.hamza.gymapp.steps.StepTracker;
import com.hamza.gymapp.ui.auth.AuthActivity;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Ana ekran: üst çubuk + 5 sekmeli alt menü (Navigation Component).
 * Sekmeler ve alt ekranlar main_graph.xml'de tanımlı.
 */
public class MainActivity extends AppCompatActivity {

    /** Alt menüdeki sekmeler: bunlarda geri oku yok, alt menü görünür */
    private static final Set<Integer> TOP_LEVEL_DESTINATIONS = new HashSet<>(Arrays.asList(
            R.id.homeFragment, R.id.programFragment, R.id.exercisesFragment,
            R.id.progressFragment, R.id.profileFragment));

    private SessionManager session;
    private ActivityMainBinding binding;
    /** Alt menü yalnızca sekme ekranlarında ve klavye kapalıyken görünür */
    private boolean onTopLevel = true;
    private boolean keyboardVisible;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);

        // Oturum yoksa giriş ekranına dönülür
        if (!session.isLoggedIn()) {
            openAuth(false);
            return;
        }

        // Hatırlatıcı işleri kurulu değilse kurulur (kuruluysa dokunulmaz)
        ReminderScheduler.ensureScheduled(this);

        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Sistem çubukları ve klavye kadar iç boşluk verilir; insets tüketilir, alt görünümler
        // ayrıca boşluk eklemez. Klavye açıkken alt menü gizlenir.
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            if (imeVisible != keyboardVisible) {
                keyboardVisible = imeVisible;
                updateBottomNav();
            }
            return WindowInsetsCompat.CONSUMED;
        });

        // Gezinme: alt menü ve üst çubuk aynı NavController'a bağlanır
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostMain);
        NavController navController = navHost.getNavController();
        AppBarConfiguration appBarConfig = new AppBarConfiguration.Builder(TOP_LEVEL_DESTINATIONS).build();
        NavigationUI.setupWithNavController(binding.toolbar, navController, appBarConfig);
        // Üst çubuktaki geri ok sistem geri tuşuyla aynı yoldan işlenir; ekranların kendi geri
        // işleyicileri (kaydedilmemiş değişiklik sorusu gibi) burada da çalışır.
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        NavigationUI.setupWithNavController(binding.bottomNav, navController);

        // Sekme dışındaki ekranlarda alt menü gizlenir
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            onTopLevel = TOP_LEVEL_DESTINATIONS.contains(destination.getId());
            updateBottomNav();
        });

        // Gömülü hareket verisi (assets/seed) gerekiyorsa güncellenir; arka planda, internetsiz
        new LibraryRepository(this).prepare();

        long userId = session.getUserId();
        MainViewModel viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        viewModel.getUser(userId).observe(this, user -> {
            // Kayıtlı oturumun kullanıcısı yoksa oturum kapatılır
            if (user == null) logout();
        });
        viewModel.getProfile(userId).observe(this, profile -> {
            // Profili olmayan kullanıcı profil kurulumuna yönlendirilir
            if (profile == null) openAuth(true);
        });
    }

    /**
     * Adım sensörünü dinlemeye başlar (izin ve sensör varsa). Dinleyici ekran kapanınca değil,
     * çıkışta bırakılır; bazı cihazlarda adım sayacı yalnızca kayıtlı bir dinleyici varken artar.
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (session.isLoggedIn()) StepTracker.get(this).start();
    }

    private void updateBottomNav() {
        binding.bottomNav.setVisibility(onTopLevel && !keyboardVisible ? View.VISIBLE : View.GONE);
    }

    /** Çıkış: oturumu siler, giriş ekranına döner. */
    public void logout() {
        session.logout();
        // Çıkışta dinlenme sayacının bildirimi ve alarmı kaldırılır
        RestTimerManager.get(this).clearAll();
        // Hatırlatıcılar hesaba bağlıdır: çıkışta işler ve bildirimler kalkar
        ReminderScheduler.cancelAll(this);
        ReminderNotifications.cancelAll(this);
        StepTracker.get(this).stop();
        openAuth(false);
    }

    /** Açık Intent ile giriş akışına döner; bu ekranı kapatır. */
    private void openAuth(boolean profileSetup) {
        if (isFinishing()) return; // İki gözlemci birlikte tetiklenirse giriş ekranı bir kez açılır
        Intent intent = new Intent(this, AuthActivity.class);
        intent.putExtra(AuthActivity.EXTRA_PROFILE_SETUP, profileSetup);
        startActivity(intent);
        finish();
    }
}
