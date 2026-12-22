package com.hamza.gymapp.logic.program;

import java.util.List;

/** Şablondaki bir gün (assets/seed/program_templates.json): ad + öncelik sırasıyla hareketler. */
public class TemplateDay {

    /** Gün adı, ör. "Upper A" */
    public String name;

    /** Hareket anahtarları (ExerciseInfo.key), öncelik sırasıyla */
    public List<String> exercises;

    public TemplateDay() {
        // Gson için boş kurucu
    }

    public TemplateDay(String name, List<String> exercises) {
        this.name = name;
        this.exercises = exercises;
    }
}
