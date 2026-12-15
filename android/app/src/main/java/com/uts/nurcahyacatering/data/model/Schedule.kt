package com.uts.nurcahyacatering.data.model

import com.google.gson.annotations.SerializedName

/** Satu acara (pesanan yang tidak dibatalkan) pada jadwal. session: pagi | siang | malam. */
data class ScheduleEvent(
    val id: Int,
    @SerializedName("order_code") val orderCode: String,
    @SerializedName("event_name") val eventName: String? = null,
    @SerializedName("event_date") val eventDate: String,
    @SerializedName("event_time") val eventTime: String,
    @SerializedName("service_type") val serviceType: String,
    val address: String,
    @SerializedName("total_portions") val totalPortions: Int,
    val status: String,
    @SerializedName("customer_name") val customerName: String,
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("menu_summary") val menuSummary: String? = null,
    val session: String
)

/** Semua acara pada satu tanggal. hasConflict = lebih dari 1 acara di hari itu. */
data class ScheduleDay(
    val date: String,
    @SerializedName("total_events") val totalEvents: Int,
    @SerializedName("has_conflict") val hasConflict: Boolean,
    val events: List<ScheduleEvent>
)

/** Isi "data" dari GET /api/schedule?month=YYYY-MM. */
data class Schedule(
    val month: String,
    val days: List<ScheduleDay>
)

/** Isi "data" dari GET /api/dashboard. */
data class Dashboard(
    @SerializedName("new_orders") val newOrders: Int,
    @SerializedName("pending_payments") val pendingPayments: Int,
    @SerializedName("events_this_week") val eventsThisWeek: Int,
    @SerializedName("income_this_month") val incomeThisMonth: Long,
    @SerializedName("conflict_dates") val conflictDates: List<String>
)
