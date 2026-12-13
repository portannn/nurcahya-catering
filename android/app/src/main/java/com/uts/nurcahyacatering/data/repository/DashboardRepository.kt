package com.uts.nurcahyacatering.data.repository

import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.data.remote.ApiService
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall

/** Pintu data untuk layar Dashboard admin: ringkasan (endpoint 24) dan jadwal (endpoint 23). */
class DashboardRepository(private val apiService: ApiService) {

    suspend fun getSummary(): Resource<Dashboard> = safeApiCall { apiService.getDashboard() }

    /** @param month format "yyyy-MM", mis. "2026-12" */
    suspend fun getSchedule(month: String): Resource<Schedule> = safeApiCall { apiService.getSchedule(month) }
}
