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

/** Pesan error per kolom input register (null = kolom valid). */
data class RegisterFormErrors(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val password: String? = null,
    val confirmPassword: String? = null
) {
    val hasError: Boolean
        get() = listOf(name, email, phone, password, confirmPassword).any { it != null }
}

/** ViewModel register: validasi input (aturannya sama dengan validasi di API) lalu panggil Repository. */
class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _formErrors = MutableLiveData(RegisterFormErrors())
    val formErrors: LiveData<RegisterFormErrors> = _formErrors

    private val _registerState = MutableLiveData<Resource<User>>()
    val registerState: LiveData<Resource<User>> = _registerState

    fun register(name: String, email: String, phone: String, password: String, confirmPassword: String) {
        if (_registerState.value is Resource.Loading) return

        val errors = RegisterFormErrors(
            name = if (name.isBlank()) "Nama wajib diisi" else null,
            email = when {
                email.isBlank() -> "Email wajib diisi"
                !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Format email tidak valid"
                else -> null
            },
            // Telepon boleh kosong; kalau diisi harus 8-15 digit angka (boleh diawali +)
            phone = if (phone.isNotBlank() && !PHONE_REGEX.matches(phone.trim()))
                "Nomor telepon harus 8-15 digit angka" else null,
            password = when {
                password.isEmpty() -> "Password wajib diisi"
                password.length < 6 -> "Password minimal 6 karakter"
                else -> null
            },
            confirmPassword = if (confirmPassword != password) "Konfirmasi password tidak sama" else null
        )
        _formErrors.value = errors
        if (errors.hasError) return

        _registerState.value = Resource.Loading
        viewModelScope.launch {
            _registerState.value = repository.register(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim().ifEmpty { null },
                password = password
            )
        }
    }

    companion object {
        private val PHONE_REGEX = Regex("^[0-9+]{8,15}$")

        val Factory = viewModelFactory {
            initializer { RegisterViewModel(cateringApp.authRepository) }
        }
    }
}
