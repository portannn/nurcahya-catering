package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/**
 * Tabel `menus`. Endpoint: GET /api/menus, GET /api/menus/:id.
 * Catatan: MySQL mengirim boolean (TINYINT) sebagai angka 0/1, jadi isAvailable bertipe Int.
 * Nama field kolom bisa disesuaikan lagi kalau respons endpoint menu nanti berbeda
 * (mis. ada tambahan category_name).
 */
data class Menu(
    val id: Int,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String? = null,
    val name: String,
    val description: String? = null,
    @SerializedName("price_per_portion") val pricePerPortion: Int,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("is_available") val isAvailable: Int = 1
) {
    val available: Boolean get() = isAvailable == 1
    val isAddon: Boolean get() = categoryName.equals("Tambahan", ignoreCase = true)
}
