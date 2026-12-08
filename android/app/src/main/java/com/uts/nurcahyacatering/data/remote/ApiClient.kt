package com.uts.nurcahyacatering.data.remote

import com.uts.nurcahyacatering.BuildConfig
import com.uts.nurcahyacatering.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Membuat Retrofit + OkHttp. Alamat server dari BuildConfig.BASE_URL (diatur di app/build.gradle.kts).
 * AuthInterceptor menambahkan token ke tiap request dan memanggil onSessionExpired kalau server
 * membalas 401 pada request yang membawa token (sesi berakhir); log request/response muncul di Logcat (tag "OkHttp")
 * hanya pada build debug.
 */
class ApiClient(tokenManager: TokenManager, onSessionExpired: () -> Unit) {

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenManager, onSessionExpired))
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
            else HttpLoggingInterceptor.Level.NONE
        })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    /** Objek yang dipanggil Repository untuk memanggil endpoint. */
    val apiService: ApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL.trimEnd('/') + "/") // Retrofit wajib berakhiran "/", jadi dipastikan di sini
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
}
