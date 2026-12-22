package com.hamza.gymapp.logic.program;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.TrainingStyle;
import com.hamza.gymapp.util.Validator;

import java.util.ArrayList;
import java.util.List;

/**
 * Program gününü düzenleme kuralları: eklenen hareketin varsayılan ayarları, ayar alanlarının
 * doğrulanması, aynı hareketin tekrar eklenmemesi, son hareketin silinmemesi ve sıra değiştirme.
 * Varsayılanlar program üretimiyle (ProgramGenerator) aynı kuralları kullanır.
 */
public final class ProgramEditor {

    /** Ağır set stili seçilince önerilen set sayısı (hareket başına 2 set, tükenişe kadar) */
    public static final int HEAVY_STYLE_SETS = 2;

    /**
     * Dinlenme hedefi seçeneği (hareket ayarlarındaki sıra). Veritabanında tek alan:
     * restSecondsOverride null = stil varsayılanı, 0 = hedef yok, pozitif = özel süre.
     */
    public enum RestMode {
        STYLE_DEFAULT,
        CUSTOM,
        NONE
    }

    private ProgramEditor() {
    }

    /** Eklenen hareketin set sayısı: deneyime göre program üretimindeki ölçek. */
    public static int defaultSetCount(Experience experience) {
        return ProgramGenerator.SETS_PER_EXERCISE[experience.ordinal()];
    }

    /**
     * Eklenen hareketin stili. Gömülü listedeki hareketlerde program üretimiyle aynı kural;
     * listede olmayan hareketlerde (info = null) Hacim.
     */
    public static TrainingStyle defaultStyle(Focus focus, ExerciseInfo info) {
        return info == null ? TrainingStyle.VOLUME : ProgramGenerator.defaultStyle(focus, info);
    }

    /** Artış adımı: gömülü listede varsa oradaki değer, yoksa varsayılan. */
    public static double defaultIncrement(ExerciseInfo info) {
        return info != null ? info.incrementKg : Constants.DEFAULT_INCREMENT_KG;
    }

    /** Başlangıç ağırlığı: vücut ağırlığı hareketinde 0 (ek ağırlık), diğerlerinde boş (geçmişten veya ilk seansta). */
    public static Double defaultStartWeight(boolean bodyweight) {
        return bodyweight ? 0.0 : null;
    }

    /** Hareket bu günde zaten var mı? (Aynı hareket bir günde iki kez yer almaz.) */
    public static boolean isDuplicate(List<Long> dayExerciseIds, long exerciseId) {
        return dayExerciseIds.contains(exerciseId);
    }

    /** Günde en az bir hareket kalmalı: son hareket silinemez. */
    public static boolean canDelete(int dayExerciseCount) {
        return dayExerciseCount > 1;
    }

    /**
     * Listede index'teki elemanı delta kadar (−1 yukarı, +1 aşağı) taşır, yeni liste döndürür.
     * Hedef liste dışındaysa liste değişmeden döner.
     */
    public static <T> List<T> move(List<T> items, int index, int delta) {
        List<T> result = new ArrayList<>(items);
        int target = index + delta;
        if (index < 0 || index >= items.size() || target < 0 || target >= items.size()) return result;
        T item = result.remove(index);
        result.add(target, item);
        return result;
    }

    // --- Hareket ayarları formu ---

    public static Validator.Error checkSetCount(String raw) {
        return Validator.checkIntInRange(raw, Constants.PROGRAM_SETS_MIN, Constants.PROGRAM_SETS_MAX);
    }

    /** Alt sınır isteğe bağlı: boşsa stilin varsayılanı; doluysa 1 ile stilin üst eşiği arasında. */
    public static Validator.Error checkLowerBound(String raw, TrainingStyle style) {
        if (raw == null || raw.trim().isEmpty()) return Validator.Error.NONE;
        return Validator.checkIntInRange(raw, Constants.LOWER_BOUND_MIN, style.upperThreshold);
    }

    public static Validator.Error checkIncrement(String raw) {
        return Validator.checkDecimalInRange(raw, Constants.INCREMENT_MIN_KG, Constants.INCREMENT_MAX_KG);
    }

    public static Validator.Error checkRestSeconds(String raw) {
        return Validator.checkIntInRange(raw, Constants.REST_SECONDS_MIN, Constants.REST_SECONDS_MAX);
    }

    /** Kayıtlı değerden seçenek */
    public static RestMode restMode(Integer restSecondsOverride) {
        if (restSecondsOverride == null) return RestMode.STYLE_DEFAULT;
        return restSecondsOverride > 0 ? RestMode.CUSTOM : RestMode.NONE;
    }

    /** Seçenek + (özel sürede) girilen saniyeden kaydedilecek değer. Girdi önceden doğrulanmış olmalı. */
    public static Integer restSecondsOverride(RestMode mode, String raw) {
        switch (mode) {
            case NONE:
                return 0;
            case CUSTOM:
                return Integer.parseInt(raw.trim());
            case STYLE_DEFAULT:
            default:
                return null;
        }
    }

    /**
     * Kaydedilecek alt sınır: boş veya stilin varsayılanına eşitse null (stil değişince
     * varsayılan da onunla değişir); farklıysa girilen değer. Girdi önceden doğrulanmış olmalı.
     */
    public static Integer lowerBoundOverride(String raw, TrainingStyle style) {
        if (raw == null || raw.trim().isEmpty()) return null;
        int value = Integer.parseInt(raw.trim());
        return value == style.defaultLowerBound() ? null : value;
    }
}
