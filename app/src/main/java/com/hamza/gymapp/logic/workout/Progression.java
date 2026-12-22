package com.hamza.gymapp.logic.workout;

import java.util.List;

/**
 * Eşik tabanlı ilerleme: bir hareketin bu antrenmandaki hedef ağırlığı, aynı hareketin
 * geçmiş kayıtlarından hesaplanır (hangi programda veya serbest antrenmanda yapıldığı fark etmez).
 *
 * Kurallar:
 * 1) Geçmiş yok: programdaki başlangıç ağırlığı; o da yoksa kalibrasyon (ağırlığı kullanıcı girer).
 * 2) Son seansta planlanan tüm setler üst eşiğe ulaştı: ağırlık bir artış adımı artar.
 * 3) Ağırlık %10 azalır (artış adımına aşağı yuvarlanır):
 *    a) son seansta ilk set alt sınıra en az 2 tekrar eksik kaldı (ağırlık belirgin şekilde fazla), veya
 *    b) son iki seansta aynı ağırlıkla ilk set alt sınıra 1 tekrar eksik kaldı.
 *    Epley'e göre 1 tekrar ≈ %3 güç farkıdır; günlük performans dalgalanması bu kadar fark
 *    yaratabildiğinden tek eksik tekrar için ikinci seans beklenir.
 * 4) Diğer durumlarda son seansın ağırlığı korunur.
 * Vücut ağırlığı hareketlerinde ağırlık otomatik değişmez (girilen ek ağırlık korunur); tüm setler
 * üst eşiğe ulaşınca sadece "ek ağırlık takılabilir" bilgisi verilir.
 */
public final class Progression {

    /** Hedef ağırlığın son seansa göre nasıl belirlendiği (ekranda açıklama için) */
    public enum Change {
        /** Geçmiş yok, programdaki başlangıç ağırlığı */
        START,
        /** Geçmiş de başlangıç ağırlığı da yok: ağırlığı kullanıcı girer */
        CALIBRATION,
        KEEP,
        INCREASE,
        DECREASE
    }

    public static final class Result {
        /** Hedef ağırlık; kalibrasyonda null */
        public final Double targetWeightKg;
        public final Change change;
        /** Vücut ağırlığı hareketinde tüm setler üst eşiğe ulaştı: ek ağırlık önerilebilir */
        public final boolean addWeightTip;

        Result(Double targetWeightKg, Change change, boolean addWeightTip) {
            this.targetWeightKg = targetWeightKg;
            this.change = change;
            this.addWeightTip = addWeightTip;
        }
    }

    /** Düşüş kuralında ağırlığın çarpanı (%10 azalma) */
    public static final double DECREASE_FACTOR = 0.9;

    /** İlk set alt sınıra en az bu kadar tekrar eksik kalırsa düşüş tek seansta uygulanır */
    public static final int IMMEDIATE_DECREASE_SHORTFALL = 2;

    private static final double EPSILON = 1e-9;

    private Progression() {
    }

    /**
     * @param history       aynı hareketin geçmiş seansları, en yeni önce (en az iki tanesi yeterli)
     * @param bodyweight    vücut ağırlığı hareketi mi
     * @param startWeightKg programdaki başlangıç ağırlığı; yoksa null
     * @param incrementKg   ağırlık artış adımı
     */
    public static Result target(List<SessionRecord> history, boolean bodyweight,
                                Double startWeightKg, double incrementKg) {
        if (history.isEmpty()) {
            if (bodyweight) return new Result(startWeightKg != null ? startWeightKg : 0.0, Change.START, false);
            if (startWeightKg != null) return new Result(startWeightKg, Change.START, false);
            return new Result(null, Change.CALIBRATION, false);
        }

        SessionRecord last = history.get(0);
        double reference = last.referenceWeight();
        boolean allAtUpper = last.allSetsAtUpperThreshold();

        if (bodyweight) return new Result(reference, Change.KEEP, allAtUpper);
        if (allAtUpper) return new Result(reference + incrementKg, Change.INCREASE, false);

        Result decrease = new Result(roundDown(reference * DECREASE_FACTOR, incrementKg), Change.DECREASE, false);
        int shortfall = last.firstSetShortfall();
        if (shortfall >= IMMEDIATE_DECREASE_SHORTFALL) return decrease;
        if (shortfall > 0 && history.size() >= 2) {
            SessionRecord previous = history.get(1);
            boolean sameWeight = Math.abs(previous.referenceWeight() - reference) < EPSILON;
            if (sameWeight && previous.firstSetShortfall() > 0) return decrease;
        }
        return new Result(reference, Change.KEEP, false);
    }

    /** Artış adımına aşağı yuvarlar (adım geçersizse yuvarlamaz). */
    static double roundDown(double weightKg, double incrementKg) {
        if (incrementKg <= 0) return weightKg;
        return Math.max(0, Math.floor(weightKg / incrementKg + EPSILON) * incrementKg);
    }
}
