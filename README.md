# GymApp

Kişiye özel antrenman programı oluşturan, ağırlık artışını takip eden ve beslenme hedefi hesaplayan Android uygulaması. Java ve XML ile yazıldı; Mobil Programlama dersi projesidir.

| Ana sayfa | Program | Antrenman |
|---|---|---|
| ![Ana sayfa](docs/ekranlar/ana_sayfa.png) | ![Program](docs/ekranlar/program.png) | ![Antrenman](docs/ekranlar/antrenman.png) |

| Antrenman özeti | Haftalık rapor | Beslenme |
|---|---|---|
| ![Antrenman özeti](docs/ekranlar/ozet.png) | ![Haftalık rapor](docs/ekranlar/haftalik_rapor.png) | ![Beslenme](docs/ekranlar/beslenme.png) |

## Özellikler

- **Program:** gün sayısı, biçim (ör. Full Body, Upper/Lower, PPL) ve deneyime göre program üretimi; gün ve hareket düzenleme
- **Antrenman kaydı:** hazır dolu setler, sonraki seans için hedef ağırlık, dinlenme sayacı ve bildirimi
- **İlerleme:** seans puanı, kişisel rekorlar, gelişim grafiği, haftalık rapor ve kas radarı
- **Beslenme ve vücut:** kalori ve makro hedefi, kilo/ölçü takibi, adım sayar
- **Hareket kütüphanesi:** wger API'den indirilen hareketler, arama ve kategori filtresi
- **Hatırlatıcılar:** antrenman günü ve haftalık rapor bildirimleri

## Teknolojiler

Java 17, XML + ViewBinding, MVVM (ViewModel + LiveData), Room (SQLite), Navigation Component, Retrofit, Glide, WorkManager, JUnit. En düşük sürüm Android 8.0 (API 26).

## Kurulum

1. Depoyu klonlayın ve klasörü Android Studio'da açın (AGP 9.5 destekleyen bir sürüm gerekir).
2. Gradle senkronu bitince uygulamayı çalıştırın. API anahtarı ya da ek ayar gerekmez.

Komut satırından (`JAVA_HOME` ve `ANDROID_HOME` tanımlı olmalı):

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug sürümünde giriş ekranındaki "Demo hesabıyla dene" düğmesi örnek verili bir hesap açar. Bu hesap yalnızca cihazda oluşturulur ve release sürümünde görünmez.

## Veri ve gizlilik

- Hesap, antrenman ve vücut verileri cihazdaki veritabanında tutulur; uygulamanın kendi sunucusu yoktur.
- Şifreler düz metin olarak saklanmaz (PBKDF2-HMAC-SHA256, kullanıcıya özel tuz).
- İnternet yalnızca hareket kütüphanesi ve görselleri için kullanılır.
- Android'in yedekleme özelliği açıktır (`allowBackup`); cihaz ayarına göre uygulama verisi kullanıcının yedeğine dahil olabilir.

## Kaynaklar

Hareket verileri ve görselleri [wger](https://wger.de) projesinden gelir. İçerik Creative Commons lisanslıdır; görselin lisansı ve sahibi hareket detayında gösterilir.
