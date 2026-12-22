plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.room)
}

// Room her şema sürümünü JSON olarak buraya yazar (git'te saklanır; geçişleri (migration) doğrulamak için)
room {
    schemaDirectory("$projectDir/schemas")
}

android {
    // Kodun paket adı (R sınıfı ve ViewBinding sınıfları bu pakette üretilir)
    namespace = "com.hamza.gymapp"
    // Derlemede kullanılan Android API sürümü
    compileSdk = 37

    defaultConfig {
        // Uygulamanın telefondaki benzersiz kimliği
        applicationId = "com.hamza.gymapp"
        // Desteklenen en düşük Android sürümü: 26 = Android 8.0
        minSdk = 26
        // Uygulamanın hedeflediği (test edildiği) sürüm
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Java 17 dil özellikleri kullanılır
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        // XML layout'lar için tür güvenli erişim sınıfları üretir (findViewById yerine)
        viewBinding = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.activity)

    // Room: çalışma zamanı kütüphanesi + derleme anında SQL'i kontrol edip kod üreten işlemci
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // ViewModel ve LiveData
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // Navigation Component (Fragment geçişleri)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Listeler (RecyclerView) ve JSON okuma (Gson)
    implementation(libs.recyclerview)
    implementation(libs.gson)

    // wger REST API (Retrofit + Gson dönüştürücü) ve hareket görselleri (Glide)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.glide)

    // Hatırlatıcılar ve haftalık rapor bildirimi (WorkManager: uygulama kapalıyken ve
    // telefon yeniden başlasa da planlanan iş çalışır)
    implementation(libs.work.runtime)

    // Birim testleri (bilgisayarda çalışır, telefon gerekmez)
    testImplementation(libs.junit)
}
