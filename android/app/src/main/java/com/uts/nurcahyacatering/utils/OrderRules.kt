package com.uts.nurcahyacatering.utils

import com.uts.nurcahyacatering.data.model.Order
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Aturan bisnis pesanan (murni Kotlin agar mudah diuji unit test):
 * - Nasi kotak: minimal 30 porsi, pesan minimal H-3
 * - Prasmanan (gedung / rumah): minimal 100 porsi, pesan minimal H-14
 */
object OrderRules {

    data class Rule(val minPortions: Int, val minDaysAhead: Int, val label: String)

    val SERVICE_OPTIONS = listOf(
        Order.SERVICE_NASI_KOTAK to "Nasi kotak",
        Order.SERVICE_PRASMANAN_GEDUNG to "Prasmanan gedung",
        Order.SERVICE_PRASMANAN_RUMAH to "Prasmanan rumah"
    )

    val STATUS_FILTERS = listOf(
        null to "Semua",
        Order.STATUS_MENUNGGU_KONFIRMASI to "Menunggu konfirmasi",
        Order.STATUS_DIKONFIRMASI to "Dikonfirmasi",
        Order.STATUS_DIPROSES to "Diproses",
        Order.STATUS_DIKIRIM to "Dikirim",
        Order.STATUS_SELESAI to "Selesai",
        Order.STATUS_DIBATALKAN to "Dibatalkan"
    )

    fun ruleFor(serviceType: String): Rule = when (serviceType) {
        Order.SERVICE_NASI_KOTAK -> Rule(30, 3, "Nasi kotak")
        Order.SERVICE_PRASMANAN_GEDUNG -> Rule(100, 14, "Prasmanan gedung")
        Order.SERVICE_PRASMANAN_RUMAH -> Rule(100, 14, "Prasmanan rumah")
        else -> Rule(30, 3, "Nasi kotak")
    }

    /** Status berikutnya untuk tombol aksi utama admin (null = pesanan sudah final). */
    fun nextAdminStatus(currentStatus: String): String? = when (currentStatus) {
        Order.STATUS_MENUNGGU_KONFIRMASI -> Order.STATUS_DIKONFIRMASI
        Order.STATUS_DIKONFIRMASI -> Order.STATUS_DIPROSES
        Order.STATUS_DIPROSES -> Order.STATUS_DIKIRIM
        Order.STATUS_DIKIRIM -> Order.STATUS_SELESAI
        else -> null
    }

    /** Apakah admin masih bisa membatalkan pesanan pada status ini. */
    fun canAdminCancel(currentStatus: String): Boolean =
        currentStatus != Order.STATUS_SELESAI && currentStatus != Order.STATUS_DIBATALKAN

    /** Hitung selisih hari antara [todayDateStr] dan [eventDateStr] (format YYYY-MM-DD). */
    fun daysBetween(todayDateStr: String, eventDateStr: String): Int? = try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val today = fmt.parse(todayDateStr) ?: return null
        val event = fmt.parse(eventDateStr) ?: return null
        ((event.time - today.time) / 86_400_000L).toInt()
    } catch (_: ParseException) {
        null
    }

    fun todayDateString(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun minDateString(serviceType: String): String {
        val rule = ruleFor(serviceType)
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, rule.minDaysAhead)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun validateOrderForm(
        serviceType: String,
        eventDate: String,
        eventTime: String,
        address: String,
        totalPortions: Int,
        todayDate: String = todayDateString()
    ): String? {
        val rule = ruleFor(serviceType)
        if (totalPortions <= 0) return "Pilih minimal 1 menu beserta jumlah porsinya"
        if (totalPortions < rule.minPortions) {
            return "${rule.label} minimal ${rule.minPortions} porsi (saat ini $totalPortions porsi)"
        }
        if (eventDate.isBlank()) return "Tanggal acara wajib dipilih"
        val diff = daysBetween(todayDate, eventDate)
            ?: return "Format tanggal acara tidak valid (YYYY-MM-DD)"
        if (diff < rule.minDaysAhead) {
            return "${rule.label} minimal dipesan H-${rule.minDaysAhead} sebelum tanggal acara"
        }
        if (eventTime.isBlank()) return "Jam acara wajib dipilih"
        if (address.isBlank()) return "Alamat acara wajib diisi"
        return null
    }
}
