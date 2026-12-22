package com.hamza.gymapp.ui.exercises;

import android.content.Context;

import com.hamza.gymapp.R;

/**
 * wger kategorileri İngilizce gelir (Chest, Legs ...); ekranda Türkçe gösterilir.
 * Eşleme arrays.xml'deki category_keys ↔ category_labels dizilerinde (aynı sırayla).
 */
public final class CategoryLabels {

    private CategoryLabels() {
    }

    /** "Chest" → "Göğüs"; bilinmeyen kategori olduğu gibi döner. */
    public static String label(Context context, String key) {
        String[] keys = context.getResources().getStringArray(R.array.category_keys);
        String[] labels = context.getResources().getStringArray(R.array.category_labels);
        for (int i = 0; i < keys.length && i < labels.length; i++) {
            if (keys[i].equals(key)) return labels[i];
        }
        return key;
    }
}
