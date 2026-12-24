package com.uts.nurcahyacatering

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.uts.nurcahyacatering.data.local.TokenManager
import com.uts.nurcahyacatering.data.remote.ApiClient
import com.uts.nurcahyacatering.data.repository.AuthRepository
import com.uts.nurcahyacatering.data.repository.DashboardRepository
import com.uts.nurcahyacatering.data.repository.MenuRepository
import com.uts.nurcahyacatering.data.repository.OrderRepository
import com.uts.nurcahyacatering.data.repository.PaymentRepository
import com.uts.nurcahyacatering.utils.Navigator

/**
 * Class Application: dibuat sekali saat aplikasi mulai. Dipakai sebagai "wadah" objek bersama
 * (TokenManager, ApiClient, Repository) supaya hanya ada satu instance di seluruh aplikasi.
 * ViewModel mengambil Repository dari sini lewat Factory (lihat LoginViewModel.Factory).
 *
 * Repository baru (menu, pesanan) tinggal ditambahkan di sini dengan pola yang sama.
 */
class CateringApp : Application() {

    private val tokenManager by lazy { TokenManager(this) }
    private val apiClient by lazy { ApiClient(tokenManager, ::onSessionExpired) }

    val authRepository by lazy { AuthRepository(apiClient.apiService, tokenManager) }
    val dashboardRepository by lazy { DashboardRepository(apiClient.apiService) }
    val menuRepository by lazy { MenuRepository(apiClient.apiService) }
    val orderRepository by lazy { OrderRepository(apiClient.apiService) }
    val paymentRepository by lazy { PaymentRepository(apiClient.apiService) }

    /**
     * Dipanggil AuthInterceptor saat token ditolak server (401: kedaluwarsa / tidak valid).
     * Token sudah dihapus di interceptor; di sini user diberi tahu dan dipindah ke Login.
     * Berlaku untuk SEMUA layar, jadi layar baru tidak perlu menangani 401 sendiri.
     * Dijalankan di thread utama karena dipanggil dari thread jaringan.
     */
    private fun onSessionExpired() {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
            Navigator.toLogin(this)
        }
    }
}
