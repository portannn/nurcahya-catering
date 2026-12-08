package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/** Tabel `users`. role: "admin" atau "pelanggan". */
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String? = null,
    val role: String,
    @SerializedName("created_at") val createdAt: String? = null
) {
    val isAdmin: Boolean get() = role == ROLE_ADMIN

    companion object {
        const val ROLE_ADMIN = "admin"
        const val ROLE_PELANGGAN = "pelanggan"
    }
}
