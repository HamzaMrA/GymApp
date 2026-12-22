package com.hamza.gymapp.logic.program;

import java.util.List;

/**
 * Sıra modeli: program günleri dönen bir kuyruktur. Sıradaki gün, en son tamamlanan
 * planlı antrenmanın gününden sonraki gündür (saklanmaz, kayıtlardan hesaplanır).
 *
 * Gün sıraları (position) arasında boşluk olabilir (ör. bir gün programdan çıkarılınca);
 * bu yüzden sonuç sıra değeri değil, listedeki indekstir.
 */
public final class Rotation {

    private Rotation() {
    }

    /**
     * @param dayPositions          programdaki günlerin sırası, artan düzende
     * @param lastCompletedPosition en son tamamlanan günün sırası; hiç antrenman yoksa null
     * @return sıradaki günün listedeki indeksi; liste boşsa -1
     */
    public static int nextIndex(List<Integer> dayPositions, Integer lastCompletedPosition) {
        if (dayPositions.isEmpty()) return -1;
        if (lastCompletedPosition == null) return 0;
        for (int i = 0; i < dayPositions.size(); i++) {
            if (dayPositions.get(i) > lastCompletedPosition) return i;
        }
        return 0; // son gün tamamlandıysa başa dönülür
    }
}
