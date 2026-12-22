package com.hamza.gymapp.ui;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

/**
 * Çift tıklamaya karşı güvenli gezinme. İkinci tıklama ekran değiştikten sonra işlenirse eylem yeni
 * ekranda tanımlı olmaz ve NavController IllegalArgumentException fırlatır. Buradaki metotlar
 * geçerli ekranı kontrol eder, uymayan tıklamayı yok sayar.
 */
public final class Nav {

    private Nav() {
    }

    public static void navigate(Fragment fragment, @IdRes int actionId) {
        navigate(fragment, actionId, null);
    }

    /** Eylem geçerli ekranda (veya grafiğinde) tanımlıysa gezinir. */
    public static void navigate(Fragment fragment, @IdRes int actionId, @Nullable Bundle args) {
        NavController controller = NavHostFragment.findNavController(fragment);
        NavDestination current = controller.getCurrentDestination();
        if (current == null || current.getAction(actionId) == null) return;
        controller.navigate(actionId, args);
    }

    /** Geçerli ekran beklenen ekransa bir geri gider (çift tıklamada iki ekran geri gidilmez). */
    public static void back(Fragment fragment, @IdRes int expectedCurrentId) {
        NavController controller = NavHostFragment.findNavController(fragment);
        NavDestination current = controller.getCurrentDestination();
        if (current == null || current.getId() != expectedCurrentId) return;
        controller.popBackStack();
    }
}
