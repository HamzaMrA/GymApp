package com.hamza.gymapp.data.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** WgerApi'nin tek örneği; Retrofit nesnesi bir kez kurulur. */
public final class WgerClient {

    /** Sayfalar ~1 MB olduğu için okuma zaman aşımı uzun tutulur */
    private static final int TIMEOUT_SECONDS = 30;

    /** İsteklerde gönderilen genel istemci adı (kişisel bilgi içermez) */
    private static final String USER_AGENT = "GymApp-Android/1.0 (student project)";

    private static volatile WgerApi api;

    private WgerClient() {
    }

    public static WgerApi api() {
        if (api == null) {
            synchronized (WgerClient.class) {
                if (api == null) {
                    OkHttpClient http = new OkHttpClient.Builder()
                            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                                    .header("User-Agent", USER_AGENT)
                                    .build()))
                            .build();
                    api = new Retrofit.Builder()
                            .baseUrl(WgerApi.BASE_URL)
                            .client(http)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build()
                            .create(WgerApi.class);
                }
            }
        }
        return api;
    }
}
