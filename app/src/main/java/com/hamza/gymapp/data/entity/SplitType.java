package com.hamza.gymapp.data.entity;

/** Programın bölünme türü. Kullanıcı gün sayısından bağımsız seçer; gün sayısına göre sadece öneri yapılır. */
public enum SplitType {
    /** Tüm vücut A/B (önerilen: 1–3 gün) */
    FULL_BODY,
    /** Üst/alt (önerilen: 4 gün) */
    UPPER_LOWER,
    /** Üst/alt + itiş/çekiş/bacak karışık (önerilen: 5 gün) */
    UPPER_LOWER_PPL,
    /** İtiş/çekiş/bacak × 2 (önerilen: 6–7 gün) */
    PPL
}
