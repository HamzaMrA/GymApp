package com.hamza.gymapp.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Hareket kütüphanesi (tüm kullanıcılara ortak). wger verisi çevrimdışı kullanım için yerelde
 * saklanır.
 */
@Entity(tableName = "exercises", indices = {@Index(value = "wgerId", unique = true)})
public class Exercise {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** wger'deki hareket id'si (gömülü ve indirilen hareketlerde dolu) */
    @Nullable
    public Integer wgerId;

    /** Hareket adı İngilizce kalır */
    @NonNull
    public String name = "";

    /** wger kategorisi (Chest, Back, Legs ...); kütüphane filtresinde kullanılır */
    @NonNull
    public String category = "";

    /** wger'in İngilizce açıklaması */
    @Nullable
    public String descriptionEn;

    /** Uygulamaya özel kısa Türkçe açıklama (program şablonundaki hareketlerde dolu) */
    @Nullable
    public String descriptionTr;

    /** Ana görselin adresi; görseli olmayan harekette boş (yer tutucu gösterilir) */
    @Nullable
    public String imageUrl;

    /** Görselin sahibi: CC-BY-SA atıfı için */
    @Nullable
    public String imageAuthor;

    /** Görselin küçük kopyası (liste için, 200×200) */
    @Nullable
    public String thumbnailUrl;

    /** Görselin lisansı, ör. "CC BY-SA 4.0" (atıf için) */
    @Nullable
    public String imageLicense;

    /** Vücut ağırlığıyla yapılan hareket mi: ağırlık otomatik artmaz, ağırlık alanı "ek kg" anlamındadır */
    public boolean isBodyweight;

    /** wger'den son güncelleme zamanı (epoch milisaniye) */
    public long syncedAt;
}
