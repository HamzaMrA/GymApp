package com.hamza.gymapp.logic.program;

import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.SplitType;

import java.util.ArrayList;
import java.util.List;

/**
 * Gün sayısı ve antrenman biçimi için öneri + uyarılar. Hiçbir seçimi engellemez,
 * sadece tavsiye verir. Android'e bağımlı değildir, birim testleri vardır.
 */
public final class ProgramAdvisor {

    /** Uyarı türleri; ekrandaki Türkçe metni arayüz seçer */
    public enum Warning {
        /** Gün sayısı deneyime göre önerilen aralığın üstünde */
        DAYS_ABOVE_RANGE,
        /** Gün sayısı deneyime göre önerilen aralığın altında */
        DAYS_BELOW_RANGE,
        /** 7 gün: dinlenme günü yok */
        NO_REST_DAY,
        /** 1 gün: ilerleme için az */
        TOO_FEW_DAYS,
        /** Her kas haftada ~1 kez çalışıyor */
        LOW_FREQUENCY,
        /** Full Body + 5 gün ve üstü: aynı kaslar art arda günlerde */
        FULL_BODY_TOO_OFTEN
    }

    /** Bunun altındaki kas başına haftalık sıklıkta uyarı verilir */
    static final double MIN_WEEKLY_FREQUENCY = 1.5;

    /** Full Body bu gün sayısından itibaren uyarı verir */
    static final int FULL_BODY_MAX_DAYS = 4;

    private ProgramAdvisor() {
    }

    /** Deneyime göre önerilen gün aralığı {en az, en çok}: Yeni 2–4, Orta 3–5, İleri 3–6. */
    public static int[] recommendedDayRange(Experience experience) {
        switch (experience) {
            case BEGINNER:
                return new int[]{2, 4};
            case INTERMEDIATE:
                return new int[]{3, 5};
            case ADVANCED:
            default:
                return new int[]{3, 6};
        }
    }

    /** Gün sayısına göre önerilen biçim: 1–3 Full Body, 4 Upper/Lower, 5 Upper/Lower + PPL, 6–7 PPL. */
    public static SplitType recommendedSplit(int days) {
        if (days <= 3) return SplitType.FULL_BODY;
        if (days == 4) return SplitType.UPPER_LOWER;
        if (days == 5) return SplitType.UPPER_LOWER_PPL;
        return SplitType.PPL;
    }

    /**
     * Bir kas haftada kaç kez çalışır? Biçimde her kasın kaç günde bir geldiği:
     * Full Body her gün (1), Upper/Lower 2 günde bir, Upper/Lower + PPL ~2,5 günde bir, PPL 3 günde bir.
     */
    public static double weeklyFrequencyPerMuscle(SplitType split, int days) {
        double cycle;
        switch (split) {
            case FULL_BODY:
                cycle = 1;
                break;
            case UPPER_LOWER:
                cycle = 2;
                break;
            case UPPER_LOWER_PPL:
                cycle = 2.5;
                break;
            case PPL:
            default:
                cycle = 3;
                break;
        }
        return days / cycle;
    }

    /** Seçime göre uyarılar (boş liste = uyarı yok). Aynı şeyi iki kez söylemez. */
    public static List<Warning> warnings(Experience experience, int days, SplitType split) {
        List<Warning> result = new ArrayList<>();
        int[] range = recommendedDayRange(experience);

        if (days == 1) {
            result.add(Warning.TOO_FEW_DAYS);          // "aralığın altında" ve "sıklık düşük"ü zaten kapsar
        } else if (days == 7) {
            result.add(Warning.NO_REST_DAY);           // "aralığın üstünde"yi zaten kapsar
        } else if (days > range[1]) {
            result.add(Warning.DAYS_ABOVE_RANGE);
        } else if (days < range[0]) {
            result.add(Warning.DAYS_BELOW_RANGE);
        }

        if (days > 1 && weeklyFrequencyPerMuscle(split, days) < MIN_WEEKLY_FREQUENCY) {
            result.add(Warning.LOW_FREQUENCY);
        }
        if (split == SplitType.FULL_BODY && days > FULL_BODY_MAX_DAYS) {
            result.add(Warning.FULL_BODY_TOO_OFTEN);
        }
        return result;
    }
}
