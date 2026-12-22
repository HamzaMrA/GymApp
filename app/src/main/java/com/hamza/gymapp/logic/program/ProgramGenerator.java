package com.hamza.gymapp.logic.program;

import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.Focus;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.entity.TrainingStyle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Şablondan kişiye özel program üretir. Android'e bağımlı değildir, birim testleri vardır.
 *
 * Kurallar:
 * - Deneyime göre günde ilk 4 / 5 / 6 hareket alınır; set sayısı 2 / 3 / 3
 *   (ileri seviyede ilk iki harekete +1 set).
 * - Yeni başlayanda, hareketin tanımlı bir alternatifi varsa o kullanılır (ör. Pull-up yerine
 *   Lat Pulldown); aynı hareket bir günde iki kez yer almaz.
 * - Stil: güç odağında ana bileşikler Güç; diğer durumlarda hareketin volumeStyle değeri
 *   (ör. Deadlift → Ağır set), tanımlı değilse Hacim.
 * - Başlangıç ağırlığı: bilinen kaldırış varsa Epley ile; vücut ağırlığı hareketinde 0 (ek ağırlık);
 *   diğerlerinde boş (ilk seansta kullanıcı girer).
 */
public final class ProgramGenerator {

    /** Deneyim sırasıyla (BEGINNER, INTERMEDIATE, ADVANCED) günlük hareket sayısı */
    static final int[] EXERCISES_PER_DAY = {4, 5, 6};

    /** Deneyim sırasıyla hareket başına set sayısı */
    static final int[] SETS_PER_EXERCISE = {2, 3, 3};

    /** İleri seviyede ilk kaç harekete +1 set eklenir */
    static final int ADVANCED_EXTRA_SET_EXERCISES = 2;

    private ProgramGenerator() {
    }

    public static ProgramPlan generate(SplitType split, Experience experience, Focus focus,
                                       List<TemplateDay> templateDays,
                                       Map<String, ExerciseInfo> exercises,
                                       Map<String, KnownLift> knownLifts) {
        int exerciseCount = EXERCISES_PER_DAY[experience.ordinal()];
        int baseSets = SETS_PER_EXERCISE[experience.ordinal()];

        List<ProgramPlan.Day> days = new ArrayList<>();
        for (TemplateDay templateDay : templateDays) {
            List<ProgramPlan.Item> items = new ArrayList<>();
            Set<String> usedKeys = new HashSet<>();
            for (String templateKey : templateDay.exercises) {
                if (items.size() >= exerciseCount) break;
                String key = resolveKey(templateKey, experience, exercises);
                if (!usedKeys.add(key)) continue; // alternatif günde zaten varsa sıradaki hareket alınır
                ExerciseInfo info = exercises.get(key);
                boolean extraSet = experience == Experience.ADVANCED
                        && items.size() < ADVANCED_EXTRA_SET_EXERCISES;
                TrainingStyle style = defaultStyle(focus, info);
                items.add(new ProgramPlan.Item(key, baseSets + (extraSet ? 1 : 0), style,
                        info.incrementKg, startWeight(info, style, knownLifts.get(key))));
            }
            days.add(new ProgramPlan.Day(templateDay.name, items));
        }
        return new ProgramPlan(split, days);
    }

    /** Yeni başlayanda tanımlı alternatif varsa onun anahtarı; yoksa şablondaki anahtar. */
    static String resolveKey(String key, Experience experience, Map<String, ExerciseInfo> exercises) {
        ExerciseInfo info = exercises.get(key);
        if (info == null) {
            throw new IllegalArgumentException("Şablonda bilinmeyen hareket: " + key);
        }
        if (experience == Experience.BEGINNER && info.beginnerAlternative != null) {
            if (!exercises.containsKey(info.beginnerAlternative)) {
                throw new IllegalArgumentException("Bilinmeyen alternatif: " + info.beginnerAlternative);
            }
            return info.beginnerAlternative;
        }
        return key;
    }

    /** Varsayılan stil: güç odağında ana bileşikler Güç; aksi hâlde volumeStyle, o da yoksa Hacim. */
    public static TrainingStyle defaultStyle(Focus focus, ExerciseInfo info) {
        if (focus == Focus.STRENGTH && info.mainLift) return TrainingStyle.STRENGTH;
        return info.volumeStyle != null ? info.volumeStyle : TrainingStyle.VOLUME;
    }

    /** null = ilk seansta kalibrasyon */
    static Double startWeight(ExerciseInfo info, TrainingStyle style, KnownLift lift) {
        if (info.bodyweight) return 0.0; // ek ağırlık 0'dan başlar
        if (lift == null) return null;
        return StartWeightCalculator.startWeight(lift, style.upperThreshold, info.incrementKg);
    }
}
