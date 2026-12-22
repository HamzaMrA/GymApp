package com.hamza.gymapp.logic.program;

import com.hamza.gymapp.data.entity.TrainingStyle;

/**
 * Şablondaki bir hareketin sabit bilgileri (assets/seed/exercises.json'dan Gson ile okunur).
 * Alan adları JSON'daki adlarla aynı olmalı.
 */
public class ExerciseInfo {

    /** Şablonlarda harekete verilen ad, ör. "bench_press" */
    public String key;

    /** wger.de'deki hareket kimliği */
    public int wgerId;

    /** Standart İngilizce ad */
    public String name;

    /** wger kategorisi (Chest, Back, Legs ...) */
    public String category;

    /** Vücut ağırlığıyla yapılır mı (Pull-up, Dips ...) */
    public boolean bodyweight;

    /** Ağırlık artış adımı (kg) */
    public double incrementKg;

    /** Ana bileşik hareket mi: güç odağında Güç stili alır, bilinen kaldırışlarda sorulur */
    public boolean mainLift;

    /** Ana kaslar (wger kas id'leri) */
    public int[] primary;

    /** Yardımcı kaslar (wger kas id'leri) */
    public int[] secondary;

    /** Kısa Türkçe açıklama */
    public String descriptionTr;

    /** İsteğe bağlı: yeni başlayanın programında bu hareketin yerine kullanılan hareketin anahtarı */
    public String beginnerAlternative;

    /** İsteğe bağlı: kas odağında varsayılan Hacim yerine kullanılan stil (ör. Deadlift için HEAVY) */
    public TrainingStyle volumeStyle;
}
