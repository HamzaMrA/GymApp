package com.hamza.gymapp.logic.workout;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.util.Validator;

/**
 * Bir set satırına girilen ağırlık ve tekrarın doğrulanması.
 * Ağırlık: vücut ağırlığı hareketinde ek ağırlık 0–500 kg (boş = 0), diğerlerinde 0,5–500 kg;
 * tekrar 1–100.
 */
public final class SetInput {

    public final double weightKg;
    public final int reps;
    public final Validator.Error weightError;
    public final Validator.Error repsError;

    private SetInput(double weightKg, int reps, Validator.Error weightError, Validator.Error repsError) {
        this.weightKg = weightKg;
        this.reps = reps;
        this.weightError = weightError;
        this.repsError = repsError;
    }

    public boolean isValid() {
        return weightError == Validator.Error.NONE && repsError == Validator.Error.NONE;
    }

    /** Ağırlığın alt sınırı: vücut ağırlığı hareketinde 0 (ek ağırlık yok), diğerlerinde 0,5 kg */
    public static double minWeight(boolean bodyweight) {
        return bodyweight ? Constants.SET_WEIGHT_MIN_KG : Constants.SET_WEIGHT_MIN_LOADED_KG;
    }

    public static SetInput parse(String weightText, String repsText, boolean bodyweight) {
        String weightRaw = weightText == null ? "" : weightText.trim();
        if (bodyweight && weightRaw.isEmpty()) weightRaw = "0";
        Validator.Error weightError = Validator.checkDecimalInRange(weightRaw,
                minWeight(bodyweight), Constants.SET_WEIGHT_MAX_KG);
        Validator.Error repsError = Validator.checkIntInRange(repsText,
                Constants.SET_REPS_MIN, Constants.SET_REPS_MAX);
        double weight = weightError == Validator.Error.NONE ? Validator.parseDecimal(weightRaw) : 0;
        int reps = repsError == Validator.Error.NONE ? Integer.parseInt(repsText.trim()) : 0;
        return new SetInput(weight, reps, weightError, repsError);
    }
}
