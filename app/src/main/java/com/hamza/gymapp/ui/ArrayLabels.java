package com.hamza.gymapp.ui;

import android.content.Context;

import androidx.annotation.ArrayRes;

/**
 * Enum değerlerinin Türkçe etiketleri res/values/arrays.xml'deki dizilerde durur.
 * Dizilerin sırası enum sırasıyla aynıdır: etiket = dizi[enum.ordinal()].
 */
public final class ArrayLabels {

    private ArrayLabels() {
    }

    /** Dizideki index'inci etiketi döndürür; index geçersizse boş metin. */
    public static String of(Context context, @ArrayRes int arrayRes, int index) {
        String[] labels = context.getResources().getStringArray(arrayRes);
        return (index >= 0 && index < labels.length) ? labels[index] : "";
    }
}
