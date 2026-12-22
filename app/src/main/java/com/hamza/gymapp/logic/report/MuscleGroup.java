package com.hamza.gymapp.logic.report;

import java.util.List;

/**
 * Kas radarının 10 ekseni. wger'in 15 kası gruplara toplanır (gömülü verideki kas id'leri):
 * Sırt = kanat + trapez, Biceps = biceps + brachialis, Kalf = kalf + soleus,
 * Karın = karın + yan karın + serratus.
 */
public enum MuscleGroup {
    CHEST(4),
    BACK(12, 9),
    SHOULDERS(2),
    BICEPS(1, 13),
    TRICEPS(5),
    QUADS(10),
    HAMSTRINGS(11),
    GLUTES(8),
    CALVES(7, 15),
    ABS(6, 14, 3);

    /** Bir setin ana kasına katkısı */
    public static final double PRIMARY_SHARE = 1.0;
    /** Bir setin yardımcı kasına katkısı */
    public static final double SECONDARY_SHARE = 0.5;

    private final int[] muscleIds;

    MuscleGroup(int... muscleIds) {
        this.muscleIds = muscleIds;
    }

    /** Kasın grubu; bilinmeyen kas için null */
    public static MuscleGroup ofMuscle(int muscleId) {
        for (MuscleGroup group : values()) {
            for (int id : group.muscleIds) {
                if (id == muscleId) return group;
            }
        }
        return null;
    }

    /** Hareketin bir kasa bağlantısı */
    public static final class Link {
        public final int muscleId;
        public final boolean primary;

        public Link(int muscleId, boolean primary) {
            this.muscleId = muscleId;
            this.primary = primary;
        }
    }

    /**
     * Hareketin bir setinin her gruba katkısı (dizi index'i = grubun sırası). Ana kas 1, yardımcı
     * kas 0,5; bir grubun birden çok kası çalışsa da set o grubu en fazla 1 sayar.
     */
    public static double[] shares(List<Link> links) {
        double[] shares = new double[values().length];
        for (Link link : links) {
            MuscleGroup group = ofMuscle(link.muscleId);
            if (group == null) continue;
            double share = link.primary ? PRIMARY_SHARE : SECONDARY_SHARE;
            shares[group.ordinal()] = Math.max(shares[group.ordinal()], share);
        }
        return shares;
    }
}
