package com.uts.nurcahyacatering.data.remote

import com.uts.nurcahyacatering.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Otomatis menambahkan header "Authorization: Bearer <token>" ke setiap request
 * kalau user sudah login. Jadi di ApiService TIDAK perlu mengirim token manual.
 * (Interceptor berjalan di thread OkHttp, bukan thread utama, jadi runBlocking di sini aman.)
 */
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenManager.getToken() }
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
