package com.uts.nurcahyacatering.utils

import java.text.NumberFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Pengubah data mentah dari API menjadi teks yang enak dibaca. Boleh dipakai layar mana pun.
// (Memakai SimpleDateFormat/Calendar karena java.time baru ada di Android 8, sedangkan minSdk kita 24.)

private val INDONESIA: Locale = Locale.forLanguageTag("id-ID")

/** 3500000 -> "Rp3.500.000" */
fun Long.toRupiah(): String = "Rp" + NumberFormat.getIntegerInstance(INDONESIA).format(this)

/** "2026-12-13" -> "Minggu, 13 Desember 2026". Kalau formatnya tak dikenal, dikembalikan apa adanya. */
fun String.toTanggalIndonesia(): String = try {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(this)
    if (date != null) SimpleDateFormat("EEEE, d MMMM yyyy", INDONESIA).format(date) else this
} catch (e: ParseException) {
    this
}

/** "19:00:00" -> "19:00" */
fun String.toJam(): String = take(5)

/** Nilai enum database -> label: "menunggu_konfirmasi" -> "Menunggu konfirmasi" */
fun String.toLabel(): String = replace('_', ' ').replaceFirstChar { it.uppercase(INDONESIA) }

/** Satu bulan pada kalender; month bernilai 1..12. */
data class Month(val year: Int, val month: Int) {

    /** Geser bulan: plus(1) bulan depan, plus(-1) bulan lalu (tahun ikut menyesuaikan). */
    fun plus(delta: Int): Month {
        val total = year * 12 + (month - 1) + delta
        return Month(total / 12, total % 12 + 1)
    }

    /** Format untuk parameter API: "2026-12" */
    fun toApiValue(): String = String.format(Locale.US, "%04d-%02d", year, month)

    /** Format untuk ditampilkan: "Desember 2026" */
    fun toLabel(): String {
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return SimpleDateFormat("MMMM yyyy", INDONESIA).format(calendar.time)
    }

    companion object {
        fun now(): Month {
            val calendar = Calendar.getInstance()
            return Month(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1)
        }
    }
}
