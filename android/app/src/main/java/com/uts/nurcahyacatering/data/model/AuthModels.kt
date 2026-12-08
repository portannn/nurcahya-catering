package com.uts.nurcahyacatering.data.model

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

/** Isi "data" pada respons login: token JWT + data user. */
data class LoginData(
    val token: String,
    val user: User
)
