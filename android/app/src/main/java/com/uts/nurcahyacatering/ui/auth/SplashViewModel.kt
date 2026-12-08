package com.uts.nurcahyacatering.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.data.repository.AuthRepository
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Tujuan layar setelah splash. */
enum class SplashDestination { LOGIN, CUSTOMER_HOME, ADMIN_DASHBOARD }

/**
 * ViewModel splash: membaca sesi tersimpan lalu menentukan layar tujuan.
 * Pengecekan hanya lokal (ada token atau tidak). Kalau token ternyata sudah kedaluwarsa,
 * request pertama yang ditolak server (401) akan menampilkan pesan error di layar tersebut.
 */
class SplashViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _destination = MutableLiveData<SplashDestination>()
    val destination: LiveData<SplashDestination> = _destination

    init {
        viewModelScope.launch {
            delay(SPLASH_MS) // tahan sebentar supaya logo sempat terlihat
            val session = repository.session.first()
            _destination.value = when {
                session == null -> SplashDestination.LOGIN
                session.role == User.ROLE_ADMIN -> SplashDestination.ADMIN_DASHBOARD
                else -> SplashDestination.CUSTOMER_HOME
            }
        }
    }

    companion object {
        private const val SPLASH_MS = 1200L

        // Factory: cara membuat ViewModel yang punya parameter (Repository)
        val Factory = viewModelFactory {
            initializer { SplashViewModel(cateringApp.authRepository) }
        }
    }
}
