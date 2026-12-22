package com.hamza.gymapp.logic.program;

import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.data.entity.TrainingStyle;

import java.util.List;

/**
 * Üretilen programın veritabanından bağımsız hâli. ProgramGenerator bunu üretir,
 * ProgramRepository veritabanına yazar. Üretim mantığı bu sayede cihaz olmadan test edilir.
 */
public final class ProgramPlan {

    public final SplitType splitType;
    public final List<Day> days;

    public ProgramPlan(SplitType splitType, List<Day> days) {
        this.splitType = splitType;
        this.days = days;
    }

    /** Programın bir günü */
    public static final class Day {
        public final String name;
        public final List<Item> exercises;

        public Day(String name, List<Item> exercises) {
            this.name = name;
            this.exercises = exercises;
        }
    }

    /** Gündeki bir hareket ve ayarları */
    public static final class Item {
        public final String key;
        public final int setCount;
        public final TrainingStyle style;
        public final double incrementKg;
        /** Başlangıç ağırlığı; null = ilk seansta kullanıcı girer (kalibrasyon) */
        public final Double startWeightKg;

        public Item(String key, int setCount, TrainingStyle style, double incrementKg, Double startWeightKg) {
            this.key = key;
            this.setCount = setCount;
            this.style = style;
            this.incrementKg = incrementKg;
            this.startWeightKg = startWeightKg;
        }
    }
}
