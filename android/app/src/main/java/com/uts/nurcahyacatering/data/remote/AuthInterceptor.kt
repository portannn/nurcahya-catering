package com.uts.nurcahyacatering.data.remote

import com.uts.nurcahyacatering.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Dua tugas:
 * 1) Otomatis menambahkan header "Authorization: Bearer <token>" ke setiap request
 *    kalau user sudah login. Jadi di ApiService TIDAK perlu mengirim token manual.
 * 2) Penanganan SESI BERAKHIR terpusat: kalau request yang membawa token dibalas 401
 *    (token kedaluwarsa / tidak valid), token dihapus lalu [onSessionExpired] dipanggil
 *    (CateringApp memindahkan user ke Login). Layar mana pun tidak perlu menangani 401 sendiri.
 *    Login dengan password salah juga 401, tapi request-nya TIDAK membawa token, jadi tidak ikut terhitung.
 *
 * (Interceptor berjalan di thread OkHttp, bukan thread utama, jadi runBlocking di sini aman.)
 */
class AuthInterceptor(
    private val tokenManager: TokenManager,
    private val onSessionExpired: () -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenManager.getToken() }
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        val response = chain.proceed(request)

        if (response.code == 401 && !token.isNullOrEmpty()) {
            handleSessionExpired(token)
        }
        return response
    }

    // synchronized + cek token: kalau beberapa request gagal 401 bersamaan, hanya yang pertama
    // yang menghapus token dan memindahkan ke Login (yang lain melihat token sudah hilang).
    private fun handleSessionExpired(sentToken: String) {
        synchronized(lock) {
            val currentToken = runBlocking { tokenManager.getToken() }
            if (currentToken == sentToken) {
                runBlocking { tokenManager.clear() }
                onSessionExpired()
            }
        }
    }

    private companion object {
        val lock = Any()
    }
}
