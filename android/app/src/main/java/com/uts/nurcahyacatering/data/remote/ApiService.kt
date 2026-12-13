package com.uts.nurcahyacatering.data.remote

import com.uts.nurcahyacatering.data.model.ApiResponse
import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.LoginData
import com.uts.nurcahyacatering.data.model.LoginRequest
import com.uts.nurcahyacatering.data.model.RegisterRequest
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.data.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Daftar endpoint API. Path TANPA awalan "/" karena BASE_URL sudah berakhiran "/api/".
 * Return type memakai Response<ApiResponse<T>> supaya kode HTTP dan body error tetap bisa dibaca
 * (dipakai safeApiCall di Repository).
 *
 * Cara menambah endpoint (mis. menu), cukup tambahkan di sini:
 *   @GET("menus")
 *   suspend fun getMenus(@Query("search") search: String?): Response<ApiResponse<List<Menu>>>
 */
interface ApiService {

    // --- Auth (endpoint 1-4) ---

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<User>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<LoginData>>

    @GET("auth/me")
    suspend fun me(): Response<ApiResponse<User>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<Unit>>

    // --- Jadwal & dashboard admin (endpoint 23-24) ---

    @GET("schedule")
    suspend fun getSchedule(@Query("month") month: String): Response<ApiResponse<Schedule>>

    @GET("dashboard")
    suspend fun getDashboard(): Response<ApiResponse<Dashboard>>
}
