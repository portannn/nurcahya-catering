package com.uts.nurcahyacatering.data.remote

import com.uts.nurcahyacatering.data.model.ApiResponse
import com.uts.nurcahyacatering.data.model.CreateOrderRequest
import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.LoginData
import com.uts.nurcahyacatering.data.model.LoginRequest
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.Payment
import com.uts.nurcahyacatering.data.model.RegisterRequest
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.data.model.UpdateOrderStatusRequest
import com.uts.nurcahyacatering.data.model.UpdateProfileRequest
import com.uts.nurcahyacatering.data.model.User
import com.uts.nurcahyacatering.data.model.VerifyPaymentRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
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

    @PUT("auth/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): Response<ApiResponse<User>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<Unit>>

    // --- Jadwal & dashboard admin (endpoint 23-24) ---

    @GET("schedule")
    suspend fun getSchedule(@Query("month") month: String): Response<ApiResponse<Schedule>>

    @GET("dashboard")
    suspend fun getDashboard(): Response<ApiResponse<Dashboard>>

    // --- Kategori (endpoint 5, untuk form menu) ---
    @GET("categories")
    suspend fun getCategories(): Response<ApiResponse<List<com.uts.nurcahyacatering.data.model.Category>>>

    // --- Menu (endpoint 9-13) ---

    @GET("menus")
    suspend fun getMenus(
        @Query("search") search: String? = null,
        @Query("category_id") categoryId: Int? = null
    ): Response<ApiResponse<List<Menu>>>

    @GET("menus/{id}")
    suspend fun getMenuDetail(@Path("id") id: Int): Response<ApiResponse<Menu>>

    @Multipart
    @POST("menus")
    suspend fun createMenu(
        @Part("name") name: RequestBody,
        @Part("category_id") categoryId: RequestBody,
        @Part("price_per_portion") pricePerPortion: RequestBody,
        @Part("description") description: RequestBody?,
        @Part("is_available") isAvailable: RequestBody,
        @Part image: MultipartBody.Part?
    ): Response<ApiResponse<Menu>>

    @Multipart
    @PUT("menus/{id}")
    suspend fun updateMenu(
        @Path("id") id: Int,
        @Part("name") name: RequestBody,
        @Part("category_id") categoryId: RequestBody,
        @Part("price_per_portion") pricePerPortion: RequestBody,
        @Part("description") description: RequestBody?,
        @Part("is_available") isAvailable: RequestBody,
        @Part image: MultipartBody.Part?
    ): Response<ApiResponse<Menu>>

    @DELETE("menus/{id}")
    suspend fun deleteMenu(@Path("id") id: Int): Response<ApiResponse<Unit>>

    // --- Pesanan (endpoint 14-19) ---

    @GET("orders")
    suspend fun getOrders(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("date") date: String? = null
    ): Response<ApiResponse<List<Order>>>

    @GET("orders/{id}")
    suspend fun getOrderDetail(@Path("id") id: Int): Response<ApiResponse<Order>>

    @POST("orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): Response<ApiResponse<Order>>

    @PUT("orders/{id}")
    suspend fun updateOrder(
        @Path("id") id: Int,
        @Body body: CreateOrderRequest
    ): Response<ApiResponse<Order>>

    @DELETE("orders/{id}")
    suspend fun cancelOrder(@Path("id") id: Int): Response<ApiResponse<Unit>>

    @PATCH("orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: Int,
        @Body body: UpdateOrderStatusRequest
    ): Response<ApiResponse<Order>>

    // --- Pembayaran (endpoint 20-22) ---

    @GET("orders/{id}/payments")
    suspend fun getOrderPayments(@Path("id") orderId: Int): Response<ApiResponse<List<Payment>>>

    @Multipart
    @POST("orders/{id}/payments")
    suspend fun createPayment(
        @Path("id") orderId: Int,
        @Part("method") method: RequestBody,
        @Part image: MultipartBody.Part?
    ): Response<ApiResponse<Payment>>

    @PUT("payments/{id}/verify")
    suspend fun verifyPayment(
        @Path("id") paymentId: Int,
        @Body body: VerifyPaymentRequest
    ): Response<ApiResponse<Payment>>
}
