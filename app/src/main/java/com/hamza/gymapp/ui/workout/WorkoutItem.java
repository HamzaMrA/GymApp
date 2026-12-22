package com.hamza.gymapp.ui.workout;

import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Antrenman listesinin satırları. Liste düzdür: her hareket için başlık, setler ve alt satır
 * (set ekle/sil). Değer sınıflarıdır: DiffUtil sadece değişen satırları yeniden çizer.
 */
abstract class WorkoutItem {

    static final int TYPE_HEADER = 0;
    static final int TYPE_SET = 1;
    static final int TYPE_FOOTER = 2;

    abstract int type();

    /** Satırın kimliği (aynı türde benzersiz) */
    abstract long id();

    /** İçerik karşılaştırması (DiffUtil): her alt sınıf alanlarını karşılaştırır */
    @Override
    public abstract boolean equals(Object o);

    @Override
    public abstract int hashCode();

    /** Hareket başlığı */
    static final class Header extends WorkoutItem {
        final long workoutExerciseId;
        final long exerciseId;
        final String name;
        final String target;
        @Nullable
        final String previous;
        @Nullable
        final String note;

        Header(long workoutExerciseId, long exerciseId, String name, String target,
               @Nullable String previous, @Nullable String note) {
            this.workoutExerciseId = workoutExerciseId;
            this.exerciseId = exerciseId;
            this.name = name;
            this.target = target;
            this.previous = previous;
            this.note = note;
        }

        @Override
        int type() {
            return TYPE_HEADER;
        }

        @Override
        long id() {
            return workoutExerciseId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Header)) return false;
            Header h = (Header) o;
            return workoutExerciseId == h.workoutExerciseId && exerciseId == h.exerciseId
                    && name.equals(h.name) && target.equals(h.target)
                    && Objects.equals(previous, h.previous) && Objects.equals(note, h.note);
        }

        @Override
        public int hashCode() {
            return Objects.hash(workoutExerciseId, target, previous, note);
        }
    }

    /** Set satırı */
    static final class SetRow extends WorkoutItem {
        final long setId;
        final String exerciseName;
        /** 1'den başlayan sıra */
        final int number;
        final double weightKg;
        final int reps;
        final boolean done;
        final boolean bodyweight;
        /** Kalibrasyon: ağırlık henüz bilinmiyor, alan boş gösterilir */
        final boolean weightUnknown;
        /** Canlı kayıt: ✓ ile onaylanır; değilse (kayıt modu) ✓ yok, Kaydet hepsini yazar */
        final boolean live;

        SetRow(long setId, String exerciseName, int number, double weightKg, int reps, boolean done,
               boolean bodyweight, boolean weightUnknown, boolean live) {
            this.setId = setId;
            this.exerciseName = exerciseName;
            this.number = number;
            this.weightKg = weightKg;
            this.reps = reps;
            this.done = done;
            this.bodyweight = bodyweight;
            this.weightUnknown = weightUnknown;
            this.live = live;
        }

        @Override
        int type() {
            return TYPE_SET;
        }

        @Override
        long id() {
            return setId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof SetRow)) return false;
            SetRow s = (SetRow) o;
            return setId == s.setId && number == s.number && weightKg == s.weightKg && reps == s.reps
                    && done == s.done && bodyweight == s.bodyweight && weightUnknown == s.weightUnknown
                    && live == s.live && exerciseName.equals(s.exerciseName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(setId, number, weightKg, reps, done, live);
        }
    }

    /** Hareketin alt satırı: set ekle / son seti sil */
    static final class Footer extends WorkoutItem {
        final long workoutExerciseId;
        final int setCount;

        Footer(long workoutExerciseId, int setCount) {
            this.workoutExerciseId = workoutExerciseId;
            this.setCount = setCount;
        }

        @Override
        int type() {
            return TYPE_FOOTER;
        }

        @Override
        long id() {
            return workoutExerciseId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Footer)) return false;
            Footer f = (Footer) o;
            return workoutExerciseId == f.workoutExerciseId && setCount == f.setCount;
        }

        @Override
        public int hashCode() {
            return Objects.hash(workoutExerciseId, setCount);
        }
    }
}
