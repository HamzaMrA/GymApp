package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamza.gymapp.data.entity.SplitType;

import org.junit.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

/**
 * assets/seed içindeki JSON dosyalarının tutarlılık testi. Şablon elle düzenlenince
 * yazım hatası (olmayan hareket, eksik biçim) telefona yüklemeden yakalanır.
 */
public class SeedFilesTest {

    // Birim testleri app/ klasöründe çalışır
    private static final String SEED_DIR = "src/main/assets/seed/";

    private static JsonObject read(String file) throws IOException {
        try (Reader reader = Files.newBufferedReader(Paths.get(SEED_DIR + file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    public void everyTemplateExerciseExists_andEverySplitHasDays() throws IOException {
        JsonObject seed = read("exercises.json");
        assertTrue("exercises.json'da 'version' sayısı olmalı", seed.get("version").getAsInt() > 0);
        Gson gson = new Gson();
        Set<Integer> muscleIds = new HashSet<>();
        for (JsonElement element : seed.getAsJsonArray("muscles")) {
            muscleIds.add(element.getAsJsonObject().get("id").getAsInt());
        }
        Set<String> keys = new HashSet<>();
        Set<Integer> wgerIds = new HashSet<>();
        for (JsonElement element : seed.getAsJsonArray("exercises")) {
            ExerciseInfo info = gson.fromJson(element, ExerciseInfo.class);
            assertTrue("Tekrarlanan anahtar: " + info.key, keys.add(info.key));
            assertTrue("Tekrarlanan wgerId: " + info.wgerId, wgerIds.add(info.wgerId));
            assertTrue("Artış adımı pozitif olmalı: " + info.key, info.incrementKg > 0);
            assertTrue("Türkçe açıklama eksik: " + info.key,
                    info.descriptionTr != null && !info.descriptionTr.trim().isEmpty());
            for (int id : info.primary) assertTrue(info.key + ": tanımsız kas " + id, muscleIds.contains(id));
            for (int id : info.secondary) assertTrue(info.key + ": tanımsız kas " + id, muscleIds.contains(id));
        }

        // Yeni başlayan alternatifleri de tanımlı hareket olmalı
        for (JsonElement element : seed.getAsJsonArray("exercises")) {
            ExerciseInfo info = gson.fromJson(element, ExerciseInfo.class);
            if (info.beginnerAlternative != null) {
                assertTrue(info.key + ": tanımsız alternatif " + info.beginnerAlternative,
                        keys.contains(info.beginnerAlternative));
            }
        }

        JsonObject templates = read("program_templates.json");
        for (SplitType split : SplitType.values()) {
            JsonArray days = templates.getAsJsonArray(split.name());
            assertNotNull("Şablonda biçim yok: " + split, days);
            for (JsonElement dayElement : days) {
                TemplateDay day = gson.fromJson(dayElement, TemplateDay.class);
                // En fazla 6 hareket alınır (ileri seviye); şablonda en az 6 olmalı
                assertEquals("6 hareket olmalı: " + day.name, 6, day.exercises.size());
                for (String key : day.exercises) {
                    assertTrue(day.name + " içinde tanımsız hareket: " + key, keys.contains(key));
                }
            }
        }
    }
}
