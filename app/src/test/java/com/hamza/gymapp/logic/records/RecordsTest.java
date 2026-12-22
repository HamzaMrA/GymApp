package com.hamza.gymapp.logic.records;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Kişisel rekorlar: en iyiler ve yeni rekor tespiti. */
public class RecordsTest {

    private static Records.Entry set(double kg, int reps, long day) {
        return new Records.Entry(kg, reps, day, day);
    }

    @Test
    public void best_weighted_oneRepMaxAndHeaviest() {
        List<Records.Entry> sets = Arrays.asList(
                set(80, 8, 1),   // Epley 101,3
                set(85, 5, 2),   // 99,2
                set(85, 6, 3),   // 102 → en iyi 1RM; aynı ağırlıkta daha çok tekrar → en ağır
                set(50, 20, 4)); // 83,3 ama 15 tekrarın üstü: 1RM'e girmez
        Records.Best best = Records.best(sets, false);
        assertEquals(3, best.oneRepMax.epochDay);
        assertEquals(3, best.heaviest.epochDay);
        assertNull(best.mostReps);
    }

    @Test
    public void best_highRepsDoNotInflateOneRepMax() {
        // 60 × 20 Epley'de 100 eder ama sayılmaz; 70 × 10 (93,3) rekor
        Records.Best best = Records.best(Arrays.asList(set(60, 20, 1), set(70, 10, 2)), false);
        assertEquals(2, best.oneRepMax.epochDay);
    }

    @Test
    public void newRecords_firstRecordIsNotARecord() {
        assertTrue(Records.newRecords(Collections.emptyList(),
                Collections.singletonList(set(100, 5, 1)), false).isEmpty());
    }

    @Test
    public void newRecords_detectsOneRepMaxAndWeight() {
        List<Records.Entry> before = Arrays.asList(set(80, 8, 1), set(80, 7, 1));
        // 82,5 × 8 → hem 1RM (104,5 > 101,3) hem ağırlık rekoru
        List<Records.NewRecord> both = Records.newRecords(before, Collections.singletonList(set(82.5, 8, 2)), false);
        assertEquals(2, both.size());
        assertEquals(Records.Type.ONE_REP_MAX, both.get(0).type);
        assertEquals(Records.Type.WEIGHT, both.get(1).type);
        assertEquals(82.5, both.get(1).value, 1e-9);
        assertEquals(80, both.get(1).previous, 1e-9);
        // Aynı ağırlıkta daha çok tekrar: sadece 1RM rekoru
        List<Records.NewRecord> reps = Records.newRecords(before, Collections.singletonList(set(80, 10, 2)), false);
        assertEquals(1, reps.size());
        assertEquals(Records.Type.ONE_REP_MAX, reps.get(0).type);
        // Geride kalan set rekor değil
        assertTrue(Records.newRecords(before, Collections.singletonList(set(75, 8, 2)), false).isEmpty());
    }

    @Test
    public void bodyweight_usesRepsOnly() {
        List<Records.Entry> before = Arrays.asList(set(0, 10, 1), set(0, 9, 1));
        List<Records.NewRecord> records = Records.newRecords(before, Collections.singletonList(set(0, 12, 2)), true);
        assertEquals(1, records.size());
        assertEquals(Records.Type.REPS, records.get(0).type);
        assertEquals(12, records.get(0).value, 1e-9);
        assertEquals(10, records.get(0).previous, 1e-9);
    }
}
