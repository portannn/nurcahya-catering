package com.uts.nurcahyacatering.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.uts.nurcahyacatering.data.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Satu file DataStore bernama "session" di penyimpanan privat aplikasi
private val Context.sessionDataStore by preferencesDataStore(name = "session")

/** Data sesi login yang disimpan di HP. */
data class Session(val token: String, val role: String, val name: String)

/**
 * Menyimpan token JWT, role, dan nama user memakai DataStore Preferences.
 * Semua fungsi bersifat suspend / Flow, jadi panggil dari coroutine (viewModelScope / lifecycleScope).
 */
class TokenManager(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    /** Sesi saat ini; null kalau belum login. Flow ini otomatis memberi nilai baru saat login/logout. */
    val session: Flow<Session?> = dataStore.data.map { it.toSession() }

    /** Simpan sesi setelah login berhasil. */
    suspend fun saveSession(token: String, user: User) {
        dataStore.edit {
            it[KEY_TOKEN] = token
            it[KEY_ROLE] = user.role
            it[KEY_NAME] = user.name
        }
    }

    /** Perbarui nama user di sesi lokal setelah profil diubah (Flow session otomatis ikut terbarui). */
    suspend fun updateName(name: String) {
        dataStore.edit {
            if (it[KEY_TOKEN] != null) {
                it[KEY_NAME] = name
            }
        }
    }

    /** Ambil token saja (dipakai AuthInterceptor). null kalau belum login. */
    suspend fun getToken(): String? = dataStore.data.first()[KEY_TOKEN]

    /** Hapus sesi (logout). */
    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.toSession(): Session? {
        val token = this[KEY_TOKEN] ?: return null
        return Session(token, this[KEY_ROLE].orEmpty(), this[KEY_NAME].orEmpty())
    }

    private companion object {
        val KEY_TOKEN = stringPreferencesKey("token")
        val KEY_ROLE = stringPreferencesKey("role")
        val KEY_NAME = stringPreferencesKey("name")
    }
}
