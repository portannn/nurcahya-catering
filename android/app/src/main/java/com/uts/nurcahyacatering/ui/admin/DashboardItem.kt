package com.uts.nurcahyacatering.ui.admin

import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.data.model.ScheduleEvent
import com.uts.nurcahyacatering.utils.Month
import com.uts.nurcahyacatering.utils.Resource

/**
 * Satu baris pada daftar Dashboard. `key` dipakai DiffUtil untuk mengenali baris yang sama
 * saat daftar diperbarui.
 */
sealed class DashboardItem(val key: String) {
    data class Summary(val data: Dashboard) : DashboardItem("summary")
    data class MonthNav(val month: Month) : DashboardItem("month")
    data class DayHeader(val date: String, val totalEvents: Int, val hasConflict: Boolean) :
        DashboardItem("day-$date")
    data class Event(val event: ScheduleEvent) : DashboardItem("event-${event.id}")
    data class Loading(val section: String) : DashboardItem("loading-$section")
    data class Error(val section: String, val message: String) : DashboardItem("error-$section")
    data object Empty : DashboardItem("empty")
}

private const val SUMMARY = "summary"
private const val SCHEDULE = "schedule"

/**
 * Menyusun isi daftar dari keadaan data: ringkasan, pemilih bulan, lalu jadwal per tanggal.
 * Fungsi murni (tanpa Android), jadi bisa diuji dengan unit test biasa.
 */
fun buildDashboardItems(
    summary: Resource<Dashboard>,
    month: Month,
    schedule: Resource<Schedule>
): List<DashboardItem> = buildList {
    add(
        when (summary) {
            is Resource.Success -> DashboardItem.Summary(summary.data)
            is Resource.Error -> DashboardItem.Error(SUMMARY, summary.message)
            Resource.Loading -> DashboardItem.Loading(SUMMARY)
        }
    )
    add(DashboardItem.MonthNav(month))

    when (schedule) {
        Resource.Loading -> add(DashboardItem.Loading(SCHEDULE))
        is Resource.Error -> add(DashboardItem.Error(SCHEDULE, schedule.message))
        is Resource.Success -> {
            if (schedule.data.days.isEmpty()) add(DashboardItem.Empty)
            for (day in schedule.data.days) {
                add(DashboardItem.DayHeader(day.date, day.totalEvents, day.hasConflict))
                day.events.forEach { add(DashboardItem.Event(it)) }
            }
        }
    }
}
