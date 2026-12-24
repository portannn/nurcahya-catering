package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/**
 * Tabel `orders` (+ `order_items`). Endpoint: /api/orders.
 *
 * service_type : nasi_kotak | prasmanan_gedung | prasmanan_rumah
 * status       : menunggu_konfirmasi | diproses | dikirim | selesai | dibatalkan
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
    @SerializedName("payment_method") val paymentMethod: String = Payment.METHOD_TRANSFER,
    val status: String,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("customer_email") val customerEmail: String? = null,
    @SerializedName("menu_summary") val menuSummary: String? = null,
    val items: List<OrderItem>? = null
) {
    val wantsTesFood: Boolean get() = tesFood == 1
    val canEditOrCancelByCustomer: Boolean get() = status == STATUS_MENUNGGU_KONFIRMASI

    companion object {
        const val SERVICE_NASI_KOTAK = "nasi_kotak"
        const val SERVICE_PRASMANAN_GEDUNG = "prasmanan_gedung"
        const val SERVICE_PRASMANAN_RUMAH = "prasmanan_rumah"

        const val STATUS_MENUNGGU_KONFIRMASI = "menunggu_konfirmasi"
        const val STATUS_DIPROSES = "diproses"
        const val STATUS_DIKIRIM = "dikirim"
        const val STATUS_SELESAI = "selesai"
        const val STATUS_DIBATALKAN = "dibatalkan"
    }
}

/** Tabel `order_items`: satu baris menu di dalam pesanan. price = harga/porsi saat dipesan. */
data class OrderItem(
    val id: Int? = null,
    @SerializedName("order_id") val orderId: Int? = null,
    @SerializedName("menu_id") val menuId: Int,
    val qty: Int,
    val price: Int,
    @SerializedName("menu_name") val menuName: String? = null,
    @SerializedName("category_name") val categoryName: String? = null
) {
    val isAddon: Boolean get() = categoryName.equals("Tambahan", ignoreCase = true)
}

data class OrderItemRequest(
    @SerializedName("menu_id") val menuId: Int,
    val qty: Int
)

data class CreateOrderRequest(
    @SerializedName("service_type") val serviceType: String,
    @SerializedName("event_name") val eventName: String? = null,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("event_time") val eventTime: String,
    val address: String,
    val notes: String? = null,
    @SerializedName("tes_food") val tesFood: Int = 0,
    @SerializedName("payment_method") val paymentMethod: String = Payment.METHOD_TRANSFER,
    val items: List<OrderItemRequest>
)

data class UpdateOrderStatusRequest(
    val status: String
)
