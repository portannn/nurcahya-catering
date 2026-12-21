package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/** Body JSON untuk POST auth/login. */
data class LoginRequest(
    val email: String,
    val password: String
)

/** Body JSON untuk POST auth/register. phone boleh null (tidak ikut dikirim). */
data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String?,
    val password: String
)

/** Body JSON untuk PUT auth/me. Field password dikirim null bila user tidak mengganti password. */
data class UpdateProfileRequest(
    val name: String,
    val email: String,
    val phone: String?,
    @SerializedName("current_password") val currentPassword: String? = null,
    @SerializedName("new_password") val newPassword: String? = null
)

/** Isi "data" pada respons login: token JWT + data user. */
data class LoginData(
    val token: String,
    val user: User
)
