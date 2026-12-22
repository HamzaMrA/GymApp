package com.hamza.gymapp.data.api;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * wger "exerciseinfo" cevabındaki bir hareket. Yalnızca uygulamada kullanılan alanlar tanımlıdır;
 * Gson diğerlerini atlar.
 */
public class WgerExerciseDto {

    public int id;
    public Category category;
    public List<Muscle> muscles;
    @SerializedName("muscles_secondary")
    public List<Muscle> musclesSecondary;
    public List<Equipment> equipment;
    public List<Image> images;
    public List<Translation> translations;

    public static class Category {
        public String name;
    }

    public static class Muscle {
        public int id;
    }

    public static class Equipment {
        public String name;
    }

    public static class Image {
        /** Tam boy görselin adresi */
        public String image;
        @SerializedName("is_main")
        public boolean isMain;
        /** Lisans kimliği (1 CC-BY-SA 3, 2 CC-BY-SA 4, 3 CC0, 4 CC-BY 4, 5 ODbL) */
        public int license;
        @SerializedName("license_author")
        public String licenseAuthor;
        public Thumbnails thumbnails;
    }

    public static class Thumbnails {
        /** 200×200 */
        public String small;
        /** 400×400 */
        public String medium;
    }

    /** Bir dildeki ad ve açıklama (language 2 = İngilizce) */
    public static class Translation {
        public int language;
        public String name;
        /** HTML biçiminde (<p>…</p>) */
        public String description;
    }
}
