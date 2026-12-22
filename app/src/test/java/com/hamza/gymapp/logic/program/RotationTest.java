package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Sıra modeli: sıradaki gün, en son tamamlanan günden sonrakidir; sona gelince başa döner. */
public class RotationTest {

    @Test
    public void noWorkoutYet_startsAtFirstDay() {
        assertEquals(0, Rotation.nextIndex(Arrays.asList(0, 1, 2, 3), null));
    }

    @Test
    public void advancesAndWrapsAround() {
        assertEquals(2, Rotation.nextIndex(Arrays.asList(0, 1, 2, 3), 1));
        assertEquals(0, Rotation.nextIndex(Arrays.asList(0, 1, 2, 3), 3));
    }

    @Test
    public void gapsInPositions_returnListIndex() {
        // 1. gün programdan çıkarılmış: 0'dan sonra sıradaki gün sırası 2 olan gündür (indeks 1)
        assertEquals(1, Rotation.nextIndex(Arrays.asList(0, 2, 3), 0));
        // Tamamlanan gün artık yok (sıra 3 silinmiş): başa dönülür
        assertEquals(0, Rotation.nextIndex(Arrays.asList(0, 1, 2), 3));
    }

    @Test
    public void emptyProgram() {
        assertEquals(-1, Rotation.nextIndex(Collections.emptyList(), 2));
    }
}
