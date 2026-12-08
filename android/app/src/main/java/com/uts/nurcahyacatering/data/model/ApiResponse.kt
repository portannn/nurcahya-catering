package com.uts.nurcahyacatering.data.model

/**
 * Pembungkus SEMUA respons API: { "success": true, "message": "...", "data": ... }
 * T = tipe isi "data" (mis. User, List<Menu>). Pada respons error, data biasanya null.
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)
