package com.uts.nurcahyacatering.data.repository

import com.uts.nurcahyacatering.data.model.Payment
import com.uts.nurcahyacatering.data.model.VerifyPaymentRequest
import com.uts.nurcahyacatering.data.remote.ApiService
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/** Pintu data untuk fitur Pembayaran (endpoint 20-22). */
class PaymentRepository(private val apiService: ApiService) {

    suspend fun getOrderPayments(orderId: Int): Resource<List<Payment>> =
        safeApiCall { apiService.getOrderPayments(orderId) }

    suspend fun uploadTransferProof(orderId: Int, imageFile: File): Resource<Payment> =
        safeApiCall {
            apiService.createPayment(
                orderId = orderId,
                method = textPart(Payment.METHOD_TRANSFER),
                image = filePart(imageFile)
            )
        }

    suspend fun recordCashPayment(orderId: Int): Resource<Payment> =
        safeApiCall {
            apiService.createPayment(
                orderId = orderId,
                method = textPart(Payment.METHOD_CASH),
                image = null
            )
        }

    suspend fun verifyPayment(paymentId: Int, status: String): Resource<Payment> =
        safeApiCall { apiService.verifyPayment(paymentId, VerifyPaymentRequest(status)) }

    private fun textPart(value: String): RequestBody =
        value.toRequestBody("text/plain".toMediaType())

    private fun filePart(file: File): MultipartBody.Part {
        val mime = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val body = file.asRequestBody(mime.toMediaType())
        return MultipartBody.Part.createFormData("image", file.name, body)
    }
}
