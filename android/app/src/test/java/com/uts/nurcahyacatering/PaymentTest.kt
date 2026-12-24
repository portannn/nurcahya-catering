package com.uts.nurcahyacatering

import com.google.gson.Gson
import com.uts.nurcahyacatering.data.model.Payment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentTest {

    @Test
    fun parsePaymentTransferMenunggu() {
        val json = """
            {"id":5,"order_id":10,"amount":750000,"method":"transfer",
             "proof_image_url":"/uploads/proof.jpg","status":"menunggu",
             "verified_by":null,"verified_by_name":null,"paid_at":"2026-12-24 16:00:00"}
        """
        val payment = Gson().fromJson(json, Payment::class.java)
        assertEquals(Payment.METHOD_TRANSFER, payment.method)
        assertTrue(payment.isPending)
        assertFalse(payment.isAccepted)
        assertFalse(payment.isRejected)
        assertEquals("/uploads/proof.jpg", payment.proofImageUrl)
    }

    @Test
    fun parsePaymentCashDiterima() {
        val json = """
            {"id":6,"order_id":10,"amount":750000,"method":"cash",
             "proof_image_url":null,"status":"diterima",
             "verified_by":1,"verified_by_name":"Admin Catering","paid_at":"2026-12-24 16:30:00"}
        """
        val payment = Gson().fromJson(json, Payment::class.java)
        assertEquals(Payment.METHOD_CASH, payment.method)
        assertTrue(payment.isAccepted)
        assertEquals("Admin Catering", payment.verifiedByName)
    }
}
