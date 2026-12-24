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
    @SerializedName("verified_by_name") val verifiedByName: String? = null,
    @SerializedName("paid_at") val paidAt: String? = null
) {
    val isPending: Boolean get() = status == STATUS_MENUNGGU
    val isAccepted: Boolean get() = status == STATUS_DITERIMA
    val isRejected: Boolean get() = status == STATUS_DITOLAK

    companion object {
        const val METHOD_TRANSFER = "transfer"
        const val METHOD_CASH = "cash"

        const val STATUS_MENUNGGU = "menunggu"
        const val STATUS_DITERIMA = "diterima"
        const val STATUS_DITOLAK = "ditolak"
    }
}

data class VerifyPaymentRequest(
    val status: String
)
