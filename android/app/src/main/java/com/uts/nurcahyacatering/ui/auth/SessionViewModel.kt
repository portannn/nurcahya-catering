package com.uts.nurcahyacatering.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.local.Session
import com.uts.nurcahyacatering.data.repository.AuthRepository
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch

/**
 * ViewModel sesi login, dipakai layar-layar setelah login (beranda pelanggan, dashboard admin, dst.).
 * - session : data user yang login (nama, role). Bernilai null setelah logout -> Activity pindah ke Login.
 * - logout(): hapus token. Layar tidak perlu pindah manual, cukup mengamati `session`.
 */
class SessionViewModel(private val repository: AuthRepository) : ViewModel() {

    val session: LiveData<Session?> = repository.session.asLiveData()

    fun logout() {
        viewModelScope.launch { repository.logout() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SessionViewModel(cateringApp.authRepository) }
        }
    }
}
