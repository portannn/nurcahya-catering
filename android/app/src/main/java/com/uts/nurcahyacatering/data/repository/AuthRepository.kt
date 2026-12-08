package com.uts.nurcahyacatering.data.repository

import com.uts.nurcahyacatering.data.local.Session
import com.uts.nurcahyacatering.data.local.TokenManager
import com.uts.nurcahyacatering.data.model.LoginRequest
import com.uts.nurcahyacatering.data.model.RegisterRequest
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.data.remote.ApiService
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Repository = satu-satunya pintu data untuk ViewModel.
 * Tugasnya: memanggil ApiService, mengurus penyimpanan lokal (TokenManager),
 * dan mengembalikan hasil sebagai Resource. ViewModel tidak perlu tahu Retrofit/DataStore.
 */
class AuthRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) {

    /** Login; kalau berhasil, token + role + nama disimpan lalu user dikembalikan. */
    suspend fun login(email: String, password: String): Resource<User> {
        return when (val result = safeApiCall { apiService.login(LoginRequest(email, password)) }) {
            is Resource.Success -> {
                tokenManager.saveSession(result.data.token, result.data.user)
                Resource.Success(result.data.user)
            }
            is Resource.Error -> result
            Resource.Loading -> Resource.Loading
        }
    }

    /** Daftar akun pelanggan baru. Tidak langsung login (API tidak mengirim token). */
    suspend fun register(name: String, email: String, phone: String?, password: String): Resource<User> =
        safeApiCall { apiService.register(RegisterRequest(name, email, phone, password)) }

    /**
     * Logout. JWT stateless, jadi yang terpenting adalah menghapus token di HP.
     * Panggilan ke server hanya "best effort": gagal (mis. offline) tidak menghalangi logout.
     */
    suspend fun logout() {
        try {
            apiService.logout()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // diabaikan: token lokal tetap dihapus
        }
        tokenManager.clear()
    }

    /** Sesi tersimpan (token, role, nama); Flow ini null saat belum login. */
    val session: Flow<Session?> = tokenManager.session
}
