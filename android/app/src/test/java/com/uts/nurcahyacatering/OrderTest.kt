package com.uts.nurcahyacatering

import com.google.gson.Gson
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.utils.OrderRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderTest {

    @Test
    fun nasiKotak_validasiMinPorsiDanH3() {
        assertNotNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_NASI_KOTAK,
                eventDate = "2026-12-30",
                eventTime = "10:00",
                address = "Jl. Merdeka",
                totalPortions = 20,
                todayDate = "2026-12-24"
            )
        )
        assertNotNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_NASI_KOTAK,
                eventDate = "2026-12-26",
                eventTime = "10:00",
                address = "Jl. Merdeka",
                totalPortions = 30,
                todayDate = "2026-12-24"
            )
        )
        assertNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_NASI_KOTAK,
                eventDate = "2026-12-27",
                eventTime = "10:00",
                address = "Jl. Merdeka",
                totalPortions = 30,
                todayDate = "2026-12-24"
            )
        )
    }

    @Test
    fun prasmanan_validasiMin100PorsiDanH14() {
        assertNotNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_PRASMANAN_GEDUNG,
                eventDate = "2027-01-20",
                eventTime = "12:00",
                address = "Gedung A",
                totalPortions = 99,
                todayDate = "2026-12-24"
            )
        )
        assertNotNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_PRASMANAN_RUMAH,
                eventDate = "2027-01-06",
                eventTime = "12:00",
                address = "Rumah B",
                totalPortions = 100,
                todayDate = "2026-12-24"
            )
        )
        assertNull(
            OrderRules.validateOrderForm(
                serviceType = Order.SERVICE_PRASMANAN_RUMAH,
                eventDate = "2027-01-07",
                eventTime = "12:00",
                address = "Rumah B",
                totalPortions = 100,
                todayDate = "2026-12-24"
            )
        )
    }

    @Test
    fun transisiStatusAdmin() {
        assertEquals(Order.STATUS_DIKONFIRMASI, OrderRules.nextAdminStatus(Order.STATUS_MENUNGGU_KONFIRMASI))
        assertEquals(Order.STATUS_DIPROSES, OrderRules.nextAdminStatus(Order.STATUS_DIKONFIRMASI))
        assertEquals(Order.STATUS_DIKIRIM, OrderRules.nextAdminStatus(Order.STATUS_DIPROSES))
        assertEquals(Order.STATUS_SELESAI, OrderRules.nextAdminStatus(Order.STATUS_DIKIRIM))
        assertNull(OrderRules.nextAdminStatus(Order.STATUS_SELESAI))
        assertNull(OrderRules.nextAdminStatus(Order.STATUS_DIBATALKAN))
        assertTrue(OrderRules.canAdminCancel(Order.STATUS_DIPROSES))
        assertFalse(OrderRules.canAdminCancel(Order.STATUS_SELESAI))
        assertFalse(OrderRules.canAdminCancel(Order.STATUS_DIBATALKAN))
    }

    @Test
    fun parseOrderJsonDenganItemsDanCustomer() {
        val json = """
            {"id":1,"order_code":"ORD-20261224-001","user_id":2,"service_type":"nasi_kotak",
             "event_name":"Syukuran","event_date":"2026-12-30","event_time":"11:00:00",
             "address":"Jl. Mawar 1","total_portions":30,"total_price":750000,
             "notes":"Tanpa pedas","tes_food":1,"status":"menunggu_konfirmasi",
             "customer_name":"Budi","customer_phone":"08123","customer_email":"budi@test.com",
             "menu_summary":"Nasi Kotak Ayam Goreng x30",
             "items":[{"id":1,"order_id":1,"menu_id":1,"menu_name":"Nasi Kotak Ayam Goreng","qty":30,"price":25000}]}
        """
        val order = Gson().fromJson(json, Order::class.java)
        assertEquals("ORD-20261224-001", order.orderCode)
        assertTrue(order.wantsTesFood)
        assertTrue(order.canEditOrCancelByCustomer)
        assertEquals("Budi", order.customerName)
        assertEquals(1, order.items?.size)
        assertEquals(25000, order.items?.first()?.price)
    }
}
