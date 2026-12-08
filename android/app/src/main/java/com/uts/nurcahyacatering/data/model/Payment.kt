package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/**
 * Tabel `payments`. Endpoint: /api/orders/:id/payments dan /api/payments/:id/verify.
 * method : transfer | cash
 * status : menunggu | diterima | ditolak
 */
data class Payment(
    val id: Int,
    @SerializedName("order_id") val orderId: Int,
    val amount: Int,
    val method: String,
    @SerializedName("proof_image_url") val proofImageUrl: String? = null,
    val status: String,
    @SerializedName("verified_by") val verifiedBy: Int? = null,
    @SerializedName("paid_at") val paidAt: String? = null
)
