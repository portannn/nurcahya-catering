package com.uts.nurcahyacatering.utils

import com.uts.nurcahyacatering.BuildConfig

/**
 * Mengubah path gambar dari API (mis. "/uploads/123.jpg") menjadi URL lengkap untuk Glide.
 * Server menyajikan /uploads di root, bukan di bawah /api, jadi akhiran "api/" dibuang dari BASE_URL.
 *
 * Contoh: Glide.with(this).load(menu.imageUrl.toFullImageUrl()).into(imageView)
 */
fun String?.toFullImageUrl(): String? {
    if (isNullOrBlank()) return null
    if (startsWith("http")) return this
    val root = BuildConfig.BASE_URL.removeSuffix("/").removeSuffix("/api")
    return root + (if (startsWith("/")) this else "/$this")
}
