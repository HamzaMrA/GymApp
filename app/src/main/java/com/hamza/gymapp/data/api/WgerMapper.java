package com.hamza.gymapp.data.api;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * wger cevabını uygulamanın kullandığı sade biçime çevirir. Android'e bağımlı değildir, birim
 * testleri vardır. Kurallar: İngilizce ad yoksa hareket alınmaz; "(Custom)" kopyaları alınmaz (asıl
 * hareketin tekrarı); gömülü bir hareketle aynı adı taşıyan kopyalar alınmaz (duplicatesSeed); ana
 * görsel (is_main) yoksa ilk görsel kullanılır; ekipmanı "vücut ağırlığı" olan hareket vücut
 * ağırlığı hareketi sayılır.
 */
public final class WgerMapper {

    static final int LANGUAGE_ENGLISH = 2;
    static final String BODYWEIGHT_EQUIPMENT = "none (bodyweight exercise)";

    private WgerMapper() {
    }

    /** Uygulamaya alınacak hareket (wger'den gelen alanlar) */
    public static final class LibraryExercise {
        public int wgerId;
        public String name;
        public String category;
        public String descriptionEn;
        public boolean bodyweight;
        public String imageUrl;
        public String thumbnailUrl;
        public String imageAuthor;
        public String imageLicense;
        public int[] primaryMuscles;
        public int[] secondaryMuscles;
    }

    /** wger kullanıcılarının asıl hareketin kopyası olarak eklediği kayıtlar ("Bench Press (Custom)") */
    static final String CUSTOM_MARKER = "(custom)";

    /** Ad karşılaştırma anahtarı: büyük/küçük harf ve baştaki/sondaki boşluk fark etmez. */
    public static String nameKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * wger'de gömülü bir hareketle aynı adı taşıyan başka bir kayıt mı (iki ayrı "Leg Curl" gibi).
     * Bu kopyalar alınmaz; aynı adlı iki kayıt, hareketin geçmişini iki kayda bölebilir.
     *
     * @param seedIdsByName gömülü hareketler: ad anahtarı (nameKey) → wger kimliği
     */
    public static boolean duplicatesSeed(LibraryExercise e, Map<String, Integer> seedIdsByName) {
        Integer seedId = seedIdsByName.get(nameKey(e.name));
        return seedId != null && seedId != e.wgerId;
    }

    /** @return çevrilmiş hareket; İngilizce adı yoksa veya kullanıcı kopyasıysa null */
    public static LibraryExercise map(WgerExerciseDto dto) {
        WgerExerciseDto.Translation english = englishTranslation(dto.translations);
        if (english == null || english.name == null || english.name.trim().isEmpty()) return null;
        if (english.name.toLowerCase(Locale.ROOT).contains(CUSTOM_MARKER)) return null;

        LibraryExercise e = new LibraryExercise();
        e.wgerId = dto.id;
        e.name = english.name.trim();
        e.descriptionEn = english.description;
        e.category = dto.category != null && dto.category.name != null ? dto.category.name : "";
        e.bodyweight = isBodyweight(dto.equipment);
        e.primaryMuscles = ids(dto.muscles);
        e.secondaryMuscles = ids(dto.musclesSecondary);

        WgerExerciseDto.Image image = mainImage(dto.images);
        if (image != null) {
            e.imageUrl = image.image;
            e.thumbnailUrl = image.thumbnails != null && image.thumbnails.small != null
                    ? image.thumbnails.small : image.image;
            e.imageAuthor = image.licenseAuthor != null && !image.licenseAuthor.trim().isEmpty()
                    ? image.licenseAuthor.trim() : null;
            e.imageLicense = licenseName(image.license);
        }
        return e;
    }

    /** wger lisans kimliğinden kısa ad (atıf satırı için); bilinmiyorsa null */
    static String licenseName(int licenseId) {
        switch (licenseId) {
            case 1:
                return "CC BY-SA 3.0";
            case 2:
                return "CC BY-SA 4.0";
            case 3:
                return "CC0";
            case 4:
                return "CC BY 4.0";
            case 5:
                return "ODbL";
            default:
                return null;
        }
    }

    private static WgerExerciseDto.Translation englishTranslation(List<WgerExerciseDto.Translation> list) {
        if (list == null) return null;
        for (WgerExerciseDto.Translation t : list) {
            if (t.language == LANGUAGE_ENGLISH) return t;
        }
        return null;
    }

    private static WgerExerciseDto.Image mainImage(List<WgerExerciseDto.Image> images) {
        if (images == null || images.isEmpty()) return null;
        for (WgerExerciseDto.Image image : images) {
            if (image.isMain) return image;
        }
        return images.get(0);
    }

    private static boolean isBodyweight(List<WgerExerciseDto.Equipment> equipment) {
        if (equipment == null) return false;
        for (WgerExerciseDto.Equipment item : equipment) {
            if (BODYWEIGHT_EQUIPMENT.equals(item.name)) return true;
        }
        return false;
    }

    private static int[] ids(List<WgerExerciseDto.Muscle> muscles) {
        if (muscles == null) return new int[0];
        int[] result = new int[muscles.size()];
        for (int i = 0; i < result.length; i++) result[i] = muscles.get(i).id;
        return result;
    }
}
