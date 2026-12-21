package com.uts.nurcahyacatering.ui.auth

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

/** Pesan error per kolom di layar Akun/Profil (null = valid). */
data class ProfileFormErrors(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val currentPassword: String? = null,
    val newPassword: String? = null,
    val confirmNewPassword: String? = null
) {
    val hasError: Boolean
        get() = listOf(name, email, phone, currentPassword, newPassword, confirmNewPassword).any { it != null }
}

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val PHONE_REGEX = Regex("^[0-9+]{8,15}$")

/** Validasi murni form profil & ganti password (mudah diuji lewat JVM unit test). */
fun validateProfileForm(
    name: String,
    email: String,
    phone: String,
    currentPassword: String,
    newPassword: String,
    confirmNewPassword: String
): ProfileFormErrors {
    val trimmedName = name.trim()
    val trimmedEmail = email.trim()
    val trimmedPhone = phone.trim()
    val wantsPasswordChange =
        currentPassword.isNotEmpty() || newPassword.isNotEmpty() || confirmNewPassword.isNotEmpty()

    return ProfileFormErrors(
        name = when {
            trimmedName.isEmpty() -> "Nama wajib diisi"
            trimmedName.length > 100 -> "Nama maksimal 100 karakter"
            else -> null
        },
        email = when {
            trimmedEmail.isEmpty() -> "Email wajib diisi"
            !EMAIL_REGEX.matches(trimmedEmail) -> "Format email tidak valid"
            else -> null
        },
        phone = if (trimmedPhone.isNotEmpty() && !PHONE_REGEX.matches(trimmedPhone)) {
            "Nomor telepon harus 8-15 digit angka"
        } else null,
        currentPassword = if (wantsPasswordChange && currentPassword.isEmpty()) {
            "Password saat ini wajib diisi"
        } else null,
        newPassword = when {
            !wantsPasswordChange -> null
            newPassword.isEmpty() -> "Password baru wajib diisi"
            newPassword.length < 6 -> "Password baru minimal 6 karakter"
            else -> null
        },
        confirmNewPassword = if (wantsPasswordChange && confirmNewPassword != newPassword) {
            "Konfirmasi password baru tidak sama"
        } else null
    )
}

/** ViewModel layar Akun Saya: muat data user (GET /api/auth/me) & simpan perubahan (PUT /api/auth/me). */
class ProfileViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _profile = MutableLiveData<Resource<User>>()
    val profile: LiveData<Resource<User>> = _profile

    private val _isEditMode = MutableLiveData(false)
    val isEditMode: LiveData<Boolean> = _isEditMode

    private val _formErrors = MutableLiveData(ProfileFormErrors())
    val formErrors: LiveData<ProfileFormErrors> = _formErrors

    private val _saveState = MutableLiveData<Resource<User>?>()
    val saveState: LiveData<Resource<User>?> = _saveState

    var lastSaveChangedPassword: Boolean = false
        private set

    fun loadIfNeeded() {
        if (_profile.value is Resource.Success || _profile.value is Resource.Loading) return
        loadProfile()
    }

    fun loadProfile() {
        _profile.value = Resource.Loading
        viewModelScope.launch {
            _profile.value = repository.getProfile()
        }
    }

    fun enterEditMode() {
        _formErrors.value = ProfileFormErrors()
        _saveState.value = null
        _isEditMode.value = true
    }

    fun cancelEditMode() {
        if (_saveState.value is Resource.Loading) return
        _formErrors.value = ProfileFormErrors()
        _saveState.value = null
        _isEditMode.value = false
    }

    fun saveProfile(
        name: String,
        email: String,
        phone: String,
        currentPassword: String,
        newPassword: String,
        confirmNewPassword: String
    ) {
        if (_saveState.value is Resource.Loading) return

        val errors = validateProfileForm(
            name = name,
            email = email,
            phone = phone,
            currentPassword = currentPassword,
            newPassword = newPassword,
            confirmNewPassword = confirmNewPassword
        )
        _formErrors.value = errors
        if (errors.hasError) return

        val changePwd = newPassword.isNotEmpty()
        lastSaveChangedPassword = changePwd
        _saveState.value = Resource.Loading
        viewModelScope.launch {
            val result = repository.updateProfile(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim().ifEmpty { null },
                currentPassword = currentPassword.takeIf { changePwd },
                newPassword = newPassword.takeIf { changePwd }
            )
            if (result is Resource.Success) {
                _profile.value = result
                _isEditMode.value = false
            }
            _saveState.value = result
        }
    }

    fun clearSaveState() {
        _saveState.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ProfileViewModel(cateringApp.authRepository) }
        }
    }
}
