package com.hamza.gymapp;

/** Uygulama genelinde kullanılan sabitler. */
public final class Constants {

    private Constants() {
        // Örneği oluşturulmaz, sadece sabitleri tutar
    }

    // --- Hesap ---

    /**
     * PBKDF2-HMAC-SHA256 tur sayısı. Tur arttıkça tahmin saldırısı zorlaşır, giriş yavaşlar. OWASP
     * 600.000 tur önerir; PBKDF2 Android'de saf Java ile çalıştığı için bu değer orta sınıf
     * telefonlarda girişi birkaç saniye geciktirir. 100.000 tur yaklaşık 1 sn sürer (NIST alt
     * sınırı 10.000). Tur sayısı kullanıcı kaydında saklanır, sonradan artırılabilir.
     */
    public static final int PBKDF2_ITERATIONS = 100_000;

    /** Şifre en az bu kadar karakter olmalı */
    public static final int PASSWORD_MIN_LENGTH = 8;

    /** Ad uzunluk sınırları */
    public static final int NAME_MIN_LENGTH = 2;
    public static final int NAME_MAX_LENGTH = 40;

    // --- Profil sınırları (form doğrulaması) ---

    public static final int AGE_MIN = 13;
    public static final int AGE_MAX = 100;
    /** Bu yaşın altına uyarı gösterilir (formüller yetişkinler için) */
    public static final int ADULT_AGE = 18;

    public static final int HEIGHT_MIN_CM = 120;
    public static final int HEIGHT_MAX_CM = 230;

    public static final double WEIGHT_MIN_KG = 30;
    public static final double WEIGHT_MAX_KG = 300;

    /** Haftalık gün seçenekleri: 1–7, biçimden bağımsız; öneriler ProgramAdvisor'da */
    public static final int MIN_WEEKLY_DAYS = 1;
    public static final int MAX_WEEKLY_DAYS = 7;
    public static final int DEFAULT_WEEKLY_DAYS = 3;

    // --- Bilinen kaldırışlar ---

    public static final double KNOWN_LIFT_MIN_KG = 1;
    public static final double KNOWN_LIFT_MAX_KG = 500;
    /** Epley formülü yüksek tekrarda sapar; daha fazlası kabul edilmez */
    public static final int KNOWN_LIFT_MAX_REPS = 15;

    // --- Antrenman kaydı (set girişi) ---

    /** Set ağırlığı (kg); vücut ağırlığı hareketinde ek ağırlık, 0 olabilir */
    public static final double SET_WEIGHT_MIN_KG = 0;
    /** Vücut ağırlığı olmayan harekette en küçük ağırlık (0 kg'lık set ilerleme hesabını bozar) */
    public static final double SET_WEIGHT_MIN_LOADED_KG = 0.5;
    public static final double SET_WEIGHT_MAX_KG = 500;
    public static final int SET_REPS_MIN = 1;
    public static final int SET_REPS_MAX = 100;

    /** Haftalık raporda kıyaslanan önceki hafta sayısı ("son 4 hafta ortalaması") */
    public static final int REPORT_AVERAGE_WEEKS = 4;

    /** Kas grubu başına önerilen haftalık set aralığı (radarda gösterilir, uyarı değildir) */
    public static final int MUSCLE_SETS_LOW = 10;
    public static final int MUSCLE_SETS_HIGH = 20;

    /** Hareket detayındaki gelişim grafiğinin kapsadığı hafta sayısı (bu hafta dahil) */
    public static final int PROGRESS_WEEKS = 12;

    /** Tahmini 1RM rekorunda sayılan en yüksek tekrar (Epley formülü yüksek tekrarda sapar) */
    public static final int RECORD_MAX_REPS = 15;

    /** Artış adımı bilinmeyen hareketlerde (gömülü listede olmayan, plan dışı) kullanılır */
    public static final double DEFAULT_INCREMENT_KG = 2.5;

    // --- Program düzenleme (hareket ayarları) ---

    public static final int PROGRAM_SETS_MIN = 1;
    public static final int PROGRAM_SETS_MAX = 10;
    /** Elle girilen alt sınırın en küçük değeri; en büyüğü stilin üst eşiği */
    public static final int LOWER_BOUND_MIN = 1;
    public static final double INCREMENT_MIN_KG = 0.5;
    public static final double INCREMENT_MAX_KG = 10;
    /** Harekete özel dinlenme hedefi (sn) */
    public static final int REST_SECONDS_MIN = 15;
    public static final int REST_SECONDS_MAX = 600;

    // --- Beslenme ---

    /** Hedefe göre bakım kalorisinden fark (%): kilo alarak kas +10, kilo almadan kas 0, zayıflama −20 */
    public static final int BULK_CALORIE_PERCENT = 10;
    public static final int RECOMP_CALORIE_PERCENT = 0;
    public static final int CUT_CALORIE_PERCENT = -20;
    /** Kalori önerisinin alt sınırı: bazal metabolizma ve cinsiyete göre sabit taban (kcal) */
    public static final int CALORIE_FLOOR_MALE = 1500;
    public static final int CALORIE_FLOOR_FEMALE = 1200;
    /** Protein (g/kg): kalori açığında kas kaybını azaltmak için daha yüksek */
    public static final double PROTEIN_PER_KG_BULK = 1.8;
    public static final double PROTEIN_PER_KG_RECOMP = 2.0;
    public static final double PROTEIN_PER_KG_CUT = 2.2;
    /** VKİ bu değer ve üstündeyse protein, VKİ 25'e karşılık gelen kiloya göre hesaplanır */
    public static final double PROTEIN_REFERENCE_BMI_LIMIT = 30;
    public static final double PROTEIN_REFERENCE_BMI = 25;
    /** Yağ: kalorinin %25'i, en az 0,6 g/kg */
    public static final double FAT_CALORIE_SHARE = 0.25;
    public static final double FAT_MIN_PER_KG = 0.6;
    /** Öğün başına protein üst değeri (g/kg; kaynaklarda 0,4–0,55) ve öğün sayısı sınırları */
    public static final double PROTEIN_PER_MEAL_PER_KG = 0.55;
    public static final int MEALS_MIN = 3;
    public static final int MEALS_MAX = 6;
    /** VKİ bu değerin altındaysa zayıflama hedefinde uyarı verilir */
    public static final double UNDERWEIGHT_BMI = 18.5;

    // --- Kilo ve ölçü kaydı ---

    public static final double WAIST_MIN_CM = 40;
    public static final double WAIST_MAX_CM = 200;
    public static final double CHEST_MIN_CM = 50;
    public static final double CHEST_MAX_CM = 200;
    public static final double ARM_MIN_CM = 15;
    public static final double ARM_MAX_CM = 80;
    /** Haftalık kilo eğilimi için her 7 günlük pencerede gereken en az tartı sayısı */
    public static final int TREND_MIN_ENTRIES = 2;
    /** Kilo eğilimine göre önerilen kalori değişikliği ve toplam değişikliğin sınırı (kcal) */
    public static final int CALORIE_ADJUST_STEP = 150;
    public static final int CALORIE_ADJUST_MAX = 500;
    /** Bir kalori değişikliğinden sonra yeni öneri için beklenen gün sayısı */
    public static final int CALORIE_ADJUST_WAIT_DAYS = 7;
    /** Kilo grafiğinin kapsadığı gün sayısı */
    public static final int WEIGHT_CHART_DAYS = 56;

    // --- Adım sayar ---

    /** Günlük adım hedefi */
    public static final int STEP_GOAL = 10_000;
    /** Ortalama adımın aktivite düzeyini değiştirmesi için son 7 günde gereken en az ölçümlü gün */
    public static final int STEP_MIN_DAYS = 3;
    /** Bu ortalamanın üstü aktivite düzeyini bir kademe artırır, altı bir kademe azaltır */
    public static final int STEPS_ACTIVE = 10_000;
    public static final int STEPS_SEDENTARY = 5_000;
}
