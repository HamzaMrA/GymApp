package com.hamza.gymapp.logic.score;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hamza.gymapp.logic.workout.SessionRecord;
import com.hamza.gymapp.logic.workout.SetRecord;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Seans puanı: Tamamlama, Hedef, İlerleme ve ağırlıklı toplam (Hacim: alt sınır 6, üst 12). */
public class SessionScoreTest {

    private static List<SetRecord> sets(double kg, int... reps) {
        List<SetRecord> list = new ArrayList<>();
        for (int r : reps) list.add(new SetRecord(kg, r));
        return list;
    }

    private static SessionRecord previous(double kg, int... reps) {
        return new SessionRecord(sets(kg, reps), 3, 12, 6);
    }

    private static SessionScore.ExerciseInput planned(int plannedSets, Double target, List<SetRecord> done,
                                                      SessionRecord previous) {
        return new SessionScore.ExerciseInput(plannedSets, target, 6, false, done, previous, false);
    }

    @Test
    public void completion_countsPlannedSetsOnly_extraSetsDoNotCompensate() {
        // 3 planlı setten 2'si + 3 planlı setten 4'ü (fazlası sayılmaz) + atlanan hareket (0/3)
        List<SessionScore.ExerciseInput> exercises = Arrays.asList(
                planned(3, 60.0, sets(60, 12, 12), null),
                planned(3, 40.0, sets(40, 12, 12, 12, 12), null),
                planned(3, 50.0, Collections.emptyList(), null),
                new SessionScore.ExerciseInput(null, null, 6, false, sets(20, 10), null, false));
        assertEquals(100.0 * 5 / 9, SessionScore.completion(exercises), 1e-9);
    }

    @Test
    public void target_fullWhenRepsAndWeightReached_partialOtherwise() {
        SessionScore.ExerciseInput e = planned(2, 60.0, sets(60, 8, 4), null);
        // 1. set: 8 ≥ 6 ve 60 ≥ 60 → 1; 2. set: (4 × 60) / (6 × 60) = 0,667
        assertEquals(1.0, SessionScore.targetOfSet(e.sets.get(0), e), 1e-9);
        assertEquals(4.0 / 6, SessionScore.targetOfSet(e.sets.get(1), e), 1e-9);
        // Hedeften hafif ama tekrarı fazla: (12 × 50) / (6 × 60) > 1 → 1
        SessionScore.ExerciseInput lighter = planned(1, 60.0, sets(50, 12), null);
        assertEquals(1.0, SessionScore.targetOfSet(lighter.sets.get(0), lighter), 1e-9);
        // Hedef ağırlık yok (ilk kayıt) ve vücut ağırlığı: sadece tekrar / alt sınır
        SessionScore.ExerciseInput first = planned(1, null, sets(40, 3), null);
        assertEquals(0.5, SessionScore.targetOfSet(first.sets.get(0), first), 1e-9);
        SessionScore.ExerciseInput bodyweight = new SessionScore.ExerciseInput(1, 0.0, 6, true, sets(0, 9), null, false);
        assertEquals(1.0, SessionScore.targetOfSet(bodyweight.sets.get(0), bodyweight), 1e-9);
    }

    @Test
    public void progressOfSet_rules() {
        // Aynı ağırlık: daha çok / aynı / daha az tekrar
        assertEquals(100, SessionScore.progressOfSet(new SetRecord(60, 11), new SetRecord(60, 10), 6, false));
        assertEquals(70, SessionScore.progressOfSet(new SetRecord(60, 10), new SetRecord(60, 10), 6, false));
        assertEquals(40, SessionScore.progressOfSet(new SetRecord(60, 9), new SetRecord(60, 10), 6, false));
        // Daha ağır ve alt sınır tutturuldu
        assertEquals(100, SessionScore.progressOfSet(new SetRecord(62.5, 6), new SetRecord(60, 12), 6, false));
        // Daha ağır ama alt sınırın altında → tahmini 1RM: 62,5×5 (72,9) vs 60×12 (84) → −%13 → 0
        assertEquals(0, SessionScore.progressOfSet(new SetRecord(62.5, 5), new SetRecord(60, 12), 6, false));
        // Kurala uymayan hafifleme: 55×12 (77) vs 60×10 (80) → −%3,7 → 40
        assertEquals(40, SessionScore.progressOfSet(new SetRecord(55, 12), new SetRecord(60, 10), 6, false));
        // 57,5×12 (80,5) vs 60×10 (80) → ±%2,5 içi → 70
        assertEquals(70, SessionScore.progressOfSet(new SetRecord(57.5, 12), new SetRecord(60, 10), 6, false));
        // Vücut ağırlığı: ek ağırlık azaldıysa tekrara bakılır
        assertEquals(70, SessionScore.progressOfSet(new SetRecord(0, 12), new SetRecord(5, 8), 6, true));
    }

    @Test
    public void progress_skipsFirstRecordAndPlannedDecrease_comparesBySetPosition() {
        SessionScore.ExerciseInput first = planned(3, null, sets(60, 12, 12, 12), null);
        SessionScore.ExerciseInput decreased = new SessionScore.ExerciseInput(3, 54.0, 6, false,
                sets(54, 8, 7, 7), previous(60, 4, 4, 3), true);
        assertNull(SessionScore.progress(Arrays.asList(first, decreased)));

        // Geçen seansta 2 set vardı: 3. set kıyasa girmez. Set 1 daha çok (100), set 2 aynı (70) → 85
        SessionScore.ExerciseInput e = planned(3, 60.0, sets(60, 11, 9, 8), previous(60, 10, 9));
        assertEquals(85.0, SessionScore.progress(Collections.singletonList(e)), 1e-9);
    }

    @Test
    public void total_weightsAndMissingComponents() {
        // Tamamlama 100, Hedef 100, İlerleme 70 → 0,4×100 + 0,4×100 + 0,2×70 = 94
        SessionScore.ExerciseInput e = planned(2, 60.0, sets(60, 10, 10), previous(60, 10, 10));
        SessionScore.Result result = SessionScore.compute(Collections.singletonList(e));
        assertEquals(Integer.valueOf(100), result.completion);
        assertEquals(Integer.valueOf(100), result.target);
        assertEquals(Integer.valueOf(70), result.progress);
        assertEquals(Integer.valueOf(94), result.total);

        // İlk antrenman: İlerleme yok → Tamamlama ve Hedef eşit ağırlıkla
        SessionScore.ExerciseInput firstTime = planned(2, null, sets(40, 12), null);
        SessionScore.Result noProgress = SessionScore.compute(Collections.singletonList(firstTime));
        assertNull(noProgress.progress);
        assertEquals(Integer.valueOf(75), noProgress.total); // (50 + 100) / 2

        // Serbest antrenman: sadece İlerleme
        SessionScore.ExerciseInput free = new SessionScore.ExerciseInput(null, null, 6, false,
                sets(20, 12), previous(20, 10), false);
        SessionScore.Result freeResult = SessionScore.compute(Collections.singletonList(free));
        assertNull(freeResult.completion);
        assertNull(freeResult.target);
        assertEquals(Integer.valueOf(100), freeResult.total);

        // Hiçbir bileşen yok → puan yok
        assertNull(SessionScore.compute(Collections.emptyList()).total);
    }
}
