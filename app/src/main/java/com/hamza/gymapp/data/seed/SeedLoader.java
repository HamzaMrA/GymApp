package com.hamza.gymapp.data.seed;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamza.gymapp.data.db.AppDatabase;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.entity.Muscle;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.logic.program.ExerciseInfo;
import com.hamza.gymapp.logic.program.TemplateDay;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Uygulamanın içine gömülü JSON verilerini (assets/seed) okur ve veritabanına yazar.
 * İnternet gerekmez; şablonlar kod değiştirmeden düzenlenir.
 *
 * Sürüm takibi: exercises.json'daki "version" son uygulanan sürümden büyükse dosya yeniden
 * uygulanır (yeni hareketler eklenir, mevcutların adı/açıklaması/kasları güncellenir).
 * Dosya düzenlenip sürümü artırılınca kurulu uygulamanın veritabanı da güncellenir.
 */
public class SeedLoader {

    private static final String EXERCISES_FILE = "seed/exercises.json";
    private static final String TEMPLATES_FILE = "seed/program_templates.json";
    private static final String PREFS_NAME = "seed";
    private static final String KEY_APPLIED_VERSION = "applied_version";

    /** İki thread aynı anda tohumlamaya çalışmasın */
    private static final Object LOCK = new Object();

    // Gömülü dosya uygulama çalışırken değişmez: bir kez okunur, sonra bellekten verilir
    private static volatile JsonObject exercisesRoot;
    private static volatile Map<String, ExerciseInfo> exercisesByKey;
    private static volatile Map<Integer, ExerciseInfo> exercisesByWgerId;

    private final Context context;
    private final Gson gson = new Gson();

    public SeedLoader(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Hareket bilgileri, anahtara göre (ör. "bench_press" → bilgi); değiştirilemez liste. */
    public Map<String, ExerciseInfo> readExercises() {
        if (exercisesByKey == null) {
            synchronized (LOCK) {
                if (exercisesByKey == null) {
                    Map<String, ExerciseInfo> result = new LinkedHashMap<>();
                    for (JsonElement element : exercisesRoot().getAsJsonArray("exercises")) {
                        ExerciseInfo info = gson.fromJson(element, ExerciseInfo.class);
                        result.put(info.key, info);
                    }
                    exercisesByKey = Collections.unmodifiableMap(result);
                }
            }
        }
        return exercisesByKey;
    }

    /** Hareket bilgileri, wger kimliğine göre (veritabanındaki hareketi gömülü bilgiyle eşleştirmek için). */
    public Map<Integer, ExerciseInfo> readExercisesByWgerId() {
        if (exercisesByWgerId == null) {
            synchronized (LOCK) {
                if (exercisesByWgerId == null) {
                    Map<Integer, ExerciseInfo> result = new HashMap<>();
                    for (ExerciseInfo info : readExercises().values()) result.put(info.wgerId, info);
                    exercisesByWgerId = Collections.unmodifiableMap(result);
                }
            }
        }
        return exercisesByWgerId;
    }

    private JsonObject exercisesRoot() {
        if (exercisesRoot == null) {
            synchronized (LOCK) {
                if (exercisesRoot == null) exercisesRoot = readJson(EXERCISES_FILE);
            }
        }
        return exercisesRoot;
    }

    /** Biçim → günler. JSON'daki "_aciklama" gibi diğer alanlar atlanır. */
    public Map<SplitType, List<TemplateDay>> readTemplates() {
        JsonObject root = readJson(TEMPLATES_FILE);
        Map<SplitType, List<TemplateDay>> result = new EnumMap<>(SplitType.class);
        for (SplitType split : SplitType.values()) {
            JsonArray array = root.getAsJsonArray(split.name());
            List<TemplateDay> days = new ArrayList<>();
            for (JsonElement element : array) {
                days.add(gson.fromJson(element, TemplateDay.class));
            }
            result.put(split, days);
        }
        return result;
    }

    /**
     * Tohum verisini gerekiyorsa veritabanına yazar (ilk açılış veya dosya sürümü arttıysa).
     * Hepsi tek işlemde (transaction) yapılır. Arka plan thread'inde çağrılmalı.
     */
    public void syncSeed(AppDatabase db) {
        synchronized (LOCK) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            JsonObject root = exercisesRoot();
            int fileVersion = root.get("version").getAsInt();
            boolean upToDate = prefs.getInt(KEY_APPLIED_VERSION, 0) >= fileVersion
                    && db.exerciseDao().count() > 0;
            if (upToDate) return;

            List<Muscle> muscles = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("muscles")) {
                muscles.add(gson.fromJson(element, Muscle.class));
            }
            Map<String, ExerciseInfo> exercises = readExercises();

            // Ya hepsi yazılır ya hiçbiri: yarıda kalırsa veritabanı tutarsız kalmaz
            db.runInTransaction(() -> {
                db.exerciseDao().upsertMuscles(muscles);
                for (ExerciseInfo info : exercises.values()) {
                    Long existingId = db.exerciseDao().findIdByWgerId(info.wgerId);
                    long id;
                    if (existingId == null) {
                        Exercise exercise = new Exercise();
                        exercise.wgerId = info.wgerId;
                        exercise.name = info.name;
                        exercise.category = info.category;
                        exercise.isBodyweight = info.bodyweight;
                        exercise.descriptionTr = info.descriptionTr;
                        id = db.exerciseDao().insertExercise(exercise);
                    } else {
                        // wger'den gelen alanlara (görsel, İngilizce açıklama) dokunulmaz
                        id = existingId;
                        db.exerciseDao().updateSeedFields(id, info.name, info.category,
                                info.bodyweight, info.descriptionTr);
                        db.exerciseDao().deleteMuscleLinks(id);
                    }
                    db.exerciseDao().insertExerciseMuscles(links(id, info));
                }
            });
            prefs.edit().putInt(KEY_APPLIED_VERSION, fileVersion).apply();
        }
    }

    /** Ana ve yardımcı kas bağları */
    private static List<ExerciseMuscle> links(long exerciseId, ExerciseInfo info) {
        List<ExerciseMuscle> links = new ArrayList<>();
        for (int muscleId : info.primary) links.add(link(exerciseId, muscleId, true));
        for (int muscleId : info.secondary) links.add(link(exerciseId, muscleId, false));
        return links;
    }

    private static ExerciseMuscle link(long exerciseId, int muscleId, boolean primary) {
        ExerciseMuscle link = new ExerciseMuscle();
        link.exerciseId = exerciseId;
        link.muscleId = muscleId;
        link.isPrimary = primary;
        return link;
    }

    private JsonObject readJson(String assetPath) {
        try (Reader reader = new InputStreamReader(context.getAssets().open(assetPath), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Gömülü veri okunamadı: " + assetPath, e);
        }
    }
}
