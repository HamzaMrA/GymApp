package com.hamza.gymapp.ui.program;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.logic.program.Rotation;

import java.util.ArrayList;
import java.util.List;

/** Düz satır listesini (JOIN sonucu) günlere gruplar: her gün = ad + hareketleri. */
public final class ProgramDays {

    private ProgramDays() {
    }

    /** Bir program günü ve hareketleri */
    public static final class DayGroup {
        public final long dayId;
        public final int position;
        public final String name;
        public final List<ProgramRow> exercises = new ArrayList<>();

        DayGroup(long dayId, int position, String name) {
            this.dayId = dayId;
            this.position = position;
            this.name = name;
        }
    }

    /** Satırlar gün ve hareket sırasına göre gelir (SQL'deki ORDER BY); gün değişince yeni grup açılır. */
    public static List<DayGroup> group(List<ProgramRow> rows) {
        List<DayGroup> days = new ArrayList<>();
        DayGroup current = null;
        for (ProgramRow row : rows) {
            if (current == null || current.dayId != row.dayId) {
                current = new DayGroup(row.dayId, row.dayPosition, row.dayName);
                days.add(current);
            }
            current.exercises.add(row);
        }
        return days;
    }

    /** Sıradaki günün listedeki indeksi (Rotation); liste boşsa -1. */
    public static int nextIndex(List<DayGroup> days, Integer lastCompletedPosition) {
        List<Integer> positions = new ArrayList<>(days.size());
        for (DayGroup day : days) positions.add(day.position);
        return Rotation.nextIndex(positions, lastCompletedPosition);
    }
}
