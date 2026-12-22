package com.hamza.gymapp.data.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * wger.de REST API (ücretsiz, anahtar gerektirmez). Retrofit arayüzü; JSON cevaplar Gson ile
 * nesnelere çevrilir.
 */
public interface WgerApi {

    String BASE_URL = "https://wger.de/api/v2/";

    /** Bir sayfada istenen hareket sayısı */
    int PAGE_SIZE = 100;

    /**
     * Hareketler: kategori, kaslar, ekipman, görseller ve tüm dillerdeki ad/açıklama.
     * Örnek: GET https://wger.de/api/v2/exerciseinfo/?limit=100&offset=200
     */
    @GET("exerciseinfo/")
    Call<WgerPage<WgerExerciseDto>> getExercises(@Query("limit") int limit, @Query("offset") int offset);
}
