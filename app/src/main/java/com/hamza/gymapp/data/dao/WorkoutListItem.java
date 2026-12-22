package com.hamza.gymapp.data.dao;

import androidx.annotation.Nullable;

import com.hamza.gymapp.data.entity.WorkoutStatus;

/** Antrenman listesi satırı: antrenman + gün adı + özet sayılar (sorgu sonucu; tablo değil). */
public class WorkoutListItem {
    public long id;
    /** Gün numarası (LocalDate.toEpochDay) */
    public long date;
    public WorkoutStatus status;
    /** Canlı kayıtta başlangıç zamanı; geriye dönük kayıtta null */
    @Nullable
    public Long startedAt;
    @Nullable
    public Long finishedAt;
    /** Serbest antrenmanda null */
    @Nullable
    public Long programDayId;
    /** Program gününün adı; serbest antrenmanda null */
    @Nullable
    public String dayName;
    public int exerciseCount;
    /** Tamamlanan set sayısı */
    public int setCount;
    /** Toplam hacim: tamamlanan setlerde ağırlık × tekrar toplamı */
    public double volumeKg;

    /** Canlı (o an yapılan) antrenman mı; değilse geriye dönük kayıt veya tamamlanmış kayıt */
    public boolean isLive() {
        return status == WorkoutStatus.IN_PROGRESS && startedAt != null;
    }

    /** Henüz kaydedilmemiş geriye dönük kayıt mı */
    public boolean isPastEntry() {
        return status == WorkoutStatus.IN_PROGRESS && startedAt == null;
    }
}
