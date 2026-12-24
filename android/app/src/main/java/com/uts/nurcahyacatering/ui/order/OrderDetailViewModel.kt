package com.uts.nurcahyacatering.ui.order

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.model.Payment
import com.uts.nurcahyacatering.data.repository.OrderRepository
import com.uts.nurcahyacatering.data.repository.PaymentRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch
import java.io.File

class OrderDetailViewModel(
    private val orderRepository: OrderRepository,
    private val paymentRepository: PaymentRepository
) : ViewModel() {

    private val _order = MutableLiveData<Resource<Order>>()
    val order: LiveData<Resource<Order>> = _order

    private val _payments = MutableLiveData<Resource<List<Payment>>>()
    val payments: LiveData<Resource<List<Payment>>> = _payments

    private val _cancelResult = MutableLiveData<Resource<Unit>?>()
    val cancelResult: LiveData<Resource<Unit>?> = _cancelResult

    private val _statusResult = MutableLiveData<Resource<Order>?>()
    val statusResult: LiveData<Resource<Order>?> = _statusResult

    private val _paymentActionResult = MutableLiveData<Resource<Payment>?>()
    val paymentActionResult: LiveData<Resource<Payment>?> = _paymentActionResult

    fun load(id: Int) {
        _order.value = Resource.Loading
        viewModelScope.launch {
            _order.value = orderRepository.getOrderDetail(id)
        }
        loadPayments(id)
    }

    fun loadPayments(orderId: Int) {
        _payments.value = Resource.Loading
        viewModelScope.launch {
            _payments.value = paymentRepository.getOrderPayments(orderId)
        }
    }

    fun cancel(id: Int) {
        _cancelResult.value = Resource.Loading
        viewModelScope.launch {
            _cancelResult.value = orderRepository.cancelOrder(id)
        }
    }

    fun updateStatus(id: Int, nextStatus: String) {
        _statusResult.value = Resource.Loading
        viewModelScope.launch {
            _statusResult.value = orderRepository.updateOrderStatus(id, nextStatus)
        }
    }

    fun uploadTransferProof(orderId: Int, imageFile: File) {
        _paymentActionResult.value = Resource.Loading
        viewModelScope.launch {
            _paymentActionResult.value = paymentRepository.uploadTransferProof(orderId, imageFile)
        }
    }

    fun recordCashPayment(orderId: Int) {
        _paymentActionResult.value = Resource.Loading
        viewModelScope.launch {
            _paymentActionResult.value = paymentRepository.recordCashPayment(orderId)
        }
    }

    fun verifyPayment(paymentId: Int, status: String) {
        _paymentActionResult.value = Resource.Loading
        viewModelScope.launch {
            _paymentActionResult.value = paymentRepository.verifyPayment(paymentId, status)
        }
    }

    fun clearCancelResult() { _cancelResult.value = null }
    fun clearStatusResult() { _statusResult.value = null }
    fun clearPaymentActionResult() { _paymentActionResult.value = null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                OrderDetailViewModel(
                    cateringApp.orderRepository,
                    cateringApp.paymentRepository
                )
            }
        }
    }
}
