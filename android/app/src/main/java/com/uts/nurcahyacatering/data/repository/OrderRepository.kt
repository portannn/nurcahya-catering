package com.uts.nurcahyacatering.data.repository

import com.uts.nurcahyacatering.data.model.CreateOrderRequest
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.UpdateOrderStatusRequest
import com.uts.nurcahyacatering.data.remote.ApiService
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall

/** Pintu data untuk fitur Pesanan (endpoint 14-19). */
class OrderRepository(private val apiService: ApiService) {

    suspend fun getOrders(
        search: String? = null,
        status: String? = null,
        date: String? = null
    ): Resource<List<Order>> = safeApiCall {
        apiService.getOrders(
            search = search?.trim()?.takeIf { it.isNotEmpty() },
            status = status?.takeIf { it.isNotBlank() },
            date = date?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun getOrderDetail(id: Int): Resource<Order> =
        safeApiCall { apiService.getOrderDetail(id) }

    suspend fun createOrder(request: CreateOrderRequest): Resource<Order> =
        safeApiCall { apiService.createOrder(request) }

    suspend fun updateOrder(id: Int, request: CreateOrderRequest): Resource<Order> =
        safeApiCall { apiService.updateOrder(id, request) }

    suspend fun cancelOrder(id: Int): Resource<Unit> =
        safeApiCall { apiService.cancelOrder(id) }

    suspend fun updateOrderStatus(id: Int, status: String): Resource<Order> =
        safeApiCall { apiService.updateOrderStatus(id, UpdateOrderStatusRequest(status)) }
}
