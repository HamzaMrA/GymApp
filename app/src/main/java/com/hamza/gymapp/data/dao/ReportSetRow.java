package com.hamza.gymapp.data.dao;

/** Haftalık rapor için bir set: rekor satırına ek olarak hareketin kimliği (sorgu sonucu; tablo değil). */
public class ReportSetRow extends RecordSetRow {
    public long exerciseId;
    public String exerciseName;
    public boolean bodyweight;
}
