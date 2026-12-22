package com.hamza.gymapp.data.api;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** wger cevabının çevrilmesi (gerçek cevaptan kısaltılmış örneklerle). */
public class WgerMapperTest {

    private static final Gson GSON = new Gson();

    private static WgerExerciseDto parse(String json) {
        return GSON.fromJson(json, WgerExerciseDto.class);
    }

    @Test
    public void mapsEnglishName_mainImage_license_muscles() {
        WgerExerciseDto dto = parse("{"
                + "\"id\": 73, \"category\": {\"id\": 11, \"name\": \"Chest\"},"
                + "\"muscles\": [{\"id\": 4}], \"muscles_secondary\": [{\"id\": 2}, {\"id\": 5}],"
                + "\"equipment\": [{\"id\": 1, \"name\": \"Barbell\"}],"
                + "\"images\": ["
                + "  {\"image\": \"https://wger.de/a.webp\", \"is_main\": false, \"license\": 1, \"license_author\": \"x\"},"
                + "  {\"image\": \"https://wger.de/b.webp\", \"is_main\": true, \"license\": 2, \"license_author\": \"Ayşe\","
                + "   \"thumbnails\": {\"small\": \"https://wger.de/b.webp.200x200_q85.png\"}}],"
                + "\"translations\": ["
                + "  {\"language\": 12, \"name\": \"Press de banca\", \"description\": \"<p>es</p>\"},"
                + "  {\"language\": 2, \"name\": \" Bench Press \", \"description\": \"<p>Lie down.</p>\"}]"
                + "}");

        WgerMapper.LibraryExercise e = WgerMapper.map(dto);

        assertEquals(73, e.wgerId);
        assertEquals("Bench Press", e.name);                       // İngilizce, boşluklar kırpılmış
        assertEquals("<p>Lie down.</p>", e.descriptionEn);
        assertEquals("Chest", e.category);
        assertEquals("https://wger.de/b.webp", e.imageUrl);       // is_main olan
        assertEquals("https://wger.de/b.webp.200x200_q85.png", e.thumbnailUrl);
        assertEquals("Ayşe", e.imageAuthor);
        assertEquals("CC BY-SA 4.0", e.imageLicense);
        assertArrayEquals(new int[]{4}, e.primaryMuscles);
        assertArrayEquals(new int[]{2, 5}, e.secondaryMuscles);
        assertFalse(e.bodyweight);
    }

    @Test
    public void noEnglishTranslation_isSkipped() {
        WgerExerciseDto dto = parse("{\"id\": 1, \"translations\": [{\"language\": 1, \"name\": \"Kniebeuge\"}]}");
        assertNull(WgerMapper.map(dto));
    }

    @Test
    public void customCopies_areSkipped() {
        WgerExerciseDto dto = parse("{\"id\": 2706, \"translations\": [{\"language\": 2, \"name\": \"Dips (Custom)\"}]}");
        assertNull(WgerMapper.map(dto));
    }

    @Test
    public void bodyweightEquipment_noImage() {
        WgerExerciseDto dto = parse("{\"id\": 194, \"category\": {\"name\": \"Chest\"},"
                + "\"equipment\": [{\"name\": \"none (bodyweight exercise)\"}], \"images\": [],"
                + "\"translations\": [{\"language\": 2, \"name\": \"Dips\"}]}");
        WgerMapper.LibraryExercise e = WgerMapper.map(dto);
        assertTrue(e.bodyweight);
        assertNull(e.imageUrl);
        assertEquals(0, e.primaryMuscles.length);
    }

    @Test
    public void imageWithoutAuthorOrThumbnail() {
        WgerExerciseDto dto = parse("{\"id\": 5, \"images\": [{\"image\": \"https://wger.de/c.png\", \"license\": 9,"
                + " \"license_author\": \"\"}], \"translations\": [{\"language\": 2, \"name\": \"Row\"}]}");
        WgerMapper.LibraryExercise e = WgerMapper.map(dto);
        assertEquals("https://wger.de/c.png", e.thumbnailUrl);    // küçük kopya yoksa tam boy
        assertNull(e.imageAuthor);                                // boş yazar → null (ekranda genel atıf)
        assertNull(e.imageLicense);                               // bilinmeyen lisans
        assertEquals("", e.category);
    }

    @Test
    public void copyOfSeedName_isDuplicate_seedItselfIsNot() {
        Map<String, Integer> seed = new HashMap<>();
        seed.put(WgerMapper.nameKey("Leg Curl"), 365);
        WgerMapper.LibraryExercise copy = WgerMapper.map(parse(
                "{\"id\": 364, \"translations\": [{\"language\": 2, \"name\": \"leg curl \"}]}"));
        WgerMapper.LibraryExercise original = WgerMapper.map(parse(
                "{\"id\": 365, \"translations\": [{\"language\": 2, \"name\": \"Leg Curl\"}]}"));
        WgerMapper.LibraryExercise other = WgerMapper.map(parse(
                "{\"id\": 1, \"translations\": [{\"language\": 2, \"name\": \"Leg Curl Machine\"}]}"));

        assertTrue(WgerMapper.duplicatesSeed(copy, seed));      // aynı ad, farklı kimlik
        assertFalse(WgerMapper.duplicatesSeed(original, seed)); // gömülü hareketin kendisi
        assertFalse(WgerMapper.duplicatesSeed(other, seed));    // farklı ad
    }
}
