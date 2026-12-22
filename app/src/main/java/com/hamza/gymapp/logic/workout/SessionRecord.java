package com.hamza.gymapp.logic.workout;

import java.util.List;

/**
 * Bir hareketin geçmiş bir antrenmandaki kaydı: yapılan setler (sırasıyla) ve o gün geçerli
 * olan kural (planlanan set sayısı, üst eşik, alt sınır).
 */
public final class SessionRecord {
    /** Tamamlanan setler, sırasıyla; en az bir set içerir */
    public final List<SetRecord> sets;
    /** Planlanan set sayısı; plan dışı harekette null */
    public final Integer plannedSets;
    public final int upperThreshold;
    public final int lowerBound;

    public SessionRecord(List<SetRecord> sets, Integer plannedSets, int upperThreshold, int lowerBound) {
        if (sets.isEmpty()) throw new IllegalArgumentException("Seansta en az bir set olmalı");
        this.sets = sets;
        this.plannedSets = plannedSets;
        this.upperThreshold = upperThreshold;
        this.lowerBound = lowerBound;
    }

    /** Seansın çalışma ağırlığı: ilk setin ağırlığı */
    public double referenceWeight() {
        return sets.get(0).weightKg;
    }

    /** Planlanan setlerin hepsi yapıldı ve her sette üst eşiğe ulaşıldı mı */
    public boolean allSetsAtUpperThreshold() {
        int required = plannedSets != null ? plannedSets : 1;
        if (sets.size() < required) return false;
        for (SetRecord set : sets) {
            if (set.reps < upperThreshold) return false;
        }
        return true;
    }

    /** İlk setin alt sınıra kaç tekrar eksik kaldığı; alt sınıra ulaştıysa 0 */
    public int firstSetShortfall() {
        return Math.max(0, lowerBound - sets.get(0).reps);
    }
}
