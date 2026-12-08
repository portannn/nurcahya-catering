package com.uts.nurcahyacatering.ui.auth

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.data.repository.AuthRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch

/** Pesan error per kolom input (null = kolom valid). */
data class LoginFormErrors(val email: String? = null, val password: String? = null) {
    val hasError: Boolean get() = email != null || password != null
}

/**
 * CONTOH POLA MVVM: ViewModel memegang state layar + logika (validasi, panggil Repository).
 * Activity hanya mengamati LiveData dan menampilkannya; tidak ada logika bisnis di Activity.
 */
class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    // MutableLiveData privat (hanya ViewModel yang boleh mengubah), LiveData publik (Activity hanya membaca)
    private val _formErrors = MutableLiveData(LoginFormErrors())
    val formErrors: LiveData<LoginFormErrors> = _formErrors

    // null = belum ada proses login (kondisi awal / setelah resetState)
    private val _loginState = MutableLiveData<Resource<User>?>()
    val loginState: LiveData<Resource<User>?> = _loginState

    /** Hapus pesan error & status lama (mis. saat kembali dari layar Register). */
    fun resetState() {
        if (_loginState.value is Resource.Loading) return
        _loginState.value = null
        _formErrors.value = LoginFormErrors()
    }

    /** Dipanggil Activity saat tombol Login ditekan. */
    fun login(email: String, password: String) {
        if (_loginState.value is Resource.Loading) return // cegah klik ganda

        val errors = LoginFormErrors(
            email = when {
                email.isBlank() -> "Email wajib diisi"
                !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Format email tidak valid"
                else -> null
            },
            password = if (password.isEmpty()) "Password wajib diisi" else null
        )
        _formErrors.value = errors
        if (errors.hasError) return

        _loginState.value = Resource.Loading
        viewModelScope.launch {
            _loginState.value = repository.login(email.trim(), password)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { LoginViewModel(cateringApp.authRepository) }
        }
    }
}
