package com.hamza.gymapp.data.entity;

/**
 * İdman stili: "eşik tabanlı ilerleme" kuralının hazır ayarları.
 * Bir hareketin tüm setleri üst eşiğe ulaşınca bir sonraki seansta ağırlık artar.
 */
public enum TrainingStyle {
    /** Hacim (çift ilerleme): üst eşik 12 tekrar, ~2 dk dinlenme */
    VOLUME(12, 120),
    /** Ağır set: üst eşik 8 tekrar, az set, ~3 dk dinlenme */
    HEAVY(8, 180),
    /** Güç / lineer: üst eşik 5 tekrar, ~3 dk dinlenme */
    STRENGTH(5, 180);

    /** Tüm setlerde bu tekrara ulaşılınca ağırlık artar */
    public final int upperThreshold;
    /** Setler arası varsayılan dinlenme süresi (saniye); hareket bazında değiştirilebilir */
    public final int defaultRestSeconds;

    TrainingStyle(int upperThreshold, int defaultRestSeconds) {
        this.upperThreshold = upperThreshold;
        this.defaultRestSeconds = defaultRestSeconds;
    }

    /**
     * Varsayılan alt sınır: üst eşiğin yarısı, yukarı yuvarlanır (12→6, 8→4, 5→3).
     * İlk set bunun altında kalırsa ağırlık %10 düşer (kuralın ayrıntısı Progression sınıfında).
     */
    public int defaultLowerBound() {
        return (upperThreshold + 1) / 2;
    }

    /** Hareket için geçerli alt sınır: harekete özel değer varsa o, yoksa varsayılan. */
    public int lowerBound(Integer override) {
        return override != null ? override : defaultLowerBound();
    }

    /**
     * Üst eşikten stil (antrenman kaydında stil değil üst eşik saklanır). Eşleşme yoksa Hacim.
     */
    public static TrainingStyle fromUpperThreshold(int upperThreshold) {
        for (TrainingStyle style : values()) {
            if (style.upperThreshold == upperThreshold) return style;
        }
        return VOLUME;
    }
}
