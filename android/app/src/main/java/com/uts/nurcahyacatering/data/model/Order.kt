package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/**
 * Tabel `orders` (+ `order_items`). Endpoint: /api/orders.
 * Bentuk final respons bisa sedikit berbeda saat endpoint pesanan selesai dibuat;
 * sesuaikan field di sini (semua yang mungkin tidak ada dibuat nullable).
 *
 * service_type : nasi_kotak | prasmanan_gedung | prasmanan_rumah
 * status       : menunggu_konfirmasi | dikonfirmasi | diproses | dikirim | selesai | dibatalkan
 * tes_food     : 0/1 (TINYINT dari MySQL)
 */
data class Order(
    val id: Int,
    @SerializedName("order_code") val orderCode: String,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("service_type") val serviceType: String,
    @SerializedName("event_name") val eventName: String? = null,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("event_time") val eventTime: String,
    val address: String,
    @SerializedName("total_portions") val totalPortions: Int,
    @SerializedName("total_price") val totalPrice: Int,
    val notes: String? = null,
    @SerializedName("tes_food") val tesFood: Int = 0,
    val status: String,
    @SerializedName("created_at") val createdAt: String? = null,
    val items: List<OrderItem>? = null
)

/** Tabel `order_items`: satu baris menu di dalam pesanan. price = harga/porsi saat dipesan. */
data class OrderItem(
    val id: Int? = null,
    @SerializedName("order_id") val orderId: Int? = null,
    @SerializedName("menu_id") val menuId: Int,
    val qty: Int,
    val price: Int,
    @SerializedName("menu_name") val menuName: String? = null
)
