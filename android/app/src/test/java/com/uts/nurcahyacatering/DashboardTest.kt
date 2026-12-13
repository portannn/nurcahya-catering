package com.uts.nurcahyacatering

import com.google.gson.Gson
import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.ui.admin.DashboardItem
import com.uts.nurcahyacatering.ui.admin.buildDashboardItems
import com.uts.nurcahyacatering.utils.Month
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.toJam
import com.uts.nurcahyacatering.utils.toLabel
import com.uts.nurcahyacatering.utils.toRupiah
import com.uts.nurcahyacatering.utils.toTanggalIndonesia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test logika Dashboard (jalan di komputer, tanpa HP): ./gradlew testDebugUnitTest */
class DashboardTest {

    // Bentuk JSON sama dengan "data" yang dikirim GET /api/schedule
    private val scheduleJson = """
        {"month":"2026-12","total_events":3,"conflict_dates":["2026-12-13"],"days":[
          {"date":"2026-12-07","total_events":1,"has_conflict":false,"events":[
            {"id":4,"order_code":"D","event_name":null,"event_date":"2026-12-07","event_time":"11:00:00",
             "service_type":"nasi_kotak","address":"Jl. A","total_portions":50,"status":"selesai",
             "customer_name":"Budi","customer_phone":null,"menu_summary":null,"session":"siang"}]},
          {"date":"2026-12-13","total_events":2,"has_conflict":true,"events":[
            {"id":1,"order_code":"A","event_name":"Akad","event_date":"2026-12-13","event_time":"07:00:00",
             "service_type":"prasmanan_gedung","address":"Gedung B","total_portions":200,"status":"dikonfirmasi",
             "customer_name":"Sari","customer_phone":"0812","menu_summary":"Puding x200","session":"pagi"},
            {"id":2,"order_code":"B","event_name":"Resepsi","event_date":"2026-12-13","event_time":"19:00:00",
             "service_type":"prasmanan_rumah","address":"Jl. C","total_portions":150,"status":"menunggu_konfirmasi",
             "customer_name":"Andi","customer_phone":"0813","menu_summary":"Es Buah x150","session":"malam"}]}
        ]}
    """

    private val schedule = Gson().fromJson(scheduleJson, Schedule::class.java)
    private val summary = Gson().fromJson(
        """{"new_orders":2,"pending_payments":1,"events_this_week":3,"income_this_month":3500000,
            "conflict_dates":["2026-12-13"],"week_events":[]}""",
        Dashboard::class.java
    )
    private val december = Month(2026, 12)

    @Test
    fun jsonApiTerbacaKeModel() {
        assertEquals(3500000L, summary.incomeThisMonth)
        assertEquals(2, summary.newOrders)
        assertEquals("Akad", schedule.days[1].events[0].eventName)
        assertTrue(schedule.days[1].hasConflict)
    }

    @Test
    fun daftarUrut_ringkasan_bulan_lalu_tanggalDanAcara() {
        val items = buildDashboardItems(Resource.Success(summary), december, Resource.Success(schedule))
        assertEquals(
            listOf("summary", "month", "day-2026-12-07", "event-4", "day-2026-12-13", "event-1", "event-2"),
            items.map { it.key }
        )
    }

    @Test
    fun bulanTanpaAcaraMenampilkanKosong() {
        val empty = Schedule("2027-01", emptyList())
        val items = buildDashboardItems(Resource.Success(summary), december, Resource.Success(empty))
        assertEquals(DashboardItem.Empty, items.last())
    }

    @Test
    fun errorDanLoadingTidakSalingMenghalangi() {
        val items = buildDashboardItems(Resource.Error("Server mati"), december, Resource.Loading)
        assertEquals(listOf("error-summary", "month", "loading-schedule"), items.map { it.key })
    }

    @Test
    fun pindahBulanMelewatiTahun() {
        assertEquals(Month(2027, 1), december.plus(1))
        assertEquals(Month(2025, 12), Month(2026, 1).plus(-1))
        assertEquals("2027-01", december.plus(1).toApiValue())
        assertEquals("Desember 2026", december.toLabel())
    }

    @Test
    fun formatTeks() {
        assertEquals("Rp3.500.000", 3500000L.toRupiah())
        assertEquals("Rp0", 0L.toRupiah())
        assertEquals("Minggu, 13 Desember 2026", "2026-12-13".toTanggalIndonesia())
        assertEquals("bukan tanggal", "bukan tanggal".toTanggalIndonesia())
        assertEquals("19:00", "19:00:00".toJam())
        assertEquals("Menunggu konfirmasi", "menunggu_konfirmasi".toLabel())
    }
}
