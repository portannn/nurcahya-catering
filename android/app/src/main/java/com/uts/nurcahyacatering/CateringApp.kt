package com.uts.nurcahyacatering

import android.app.Application
import com.uts.nurcahyacatering.data.local.TokenManager
import com.uts.nurcahyacatering.data.remote.ApiClient
import com.uts.nurcahyacatering.data.repository.AuthRepository

/**
 * Class Application: dibuat sekali saat aplikasi mulai. Dipakai sebagai "wadah" objek bersama
 * (TokenManager, ApiClient, Repository) supaya hanya ada satu instance di seluruh aplikasi.
 * ViewModel mengambil Repository dari sini lewat Factory (lihat LoginViewModel.Factory).
 *
 * Repository baru (menu, pesanan) tinggal ditambahkan di sini dengan pola yang sama.
 */
class CateringApp : Application() {

    private val tokenManager by lazy { TokenManager(this) }
    private val apiClient by lazy { ApiClient(tokenManager) }

    val authRepository by lazy { AuthRepository(apiClient.apiService, tokenManager) }
    // val menuRepository by lazy { MenuRepository(apiClient.apiService) }   // contoh untuk anggota lain
}
