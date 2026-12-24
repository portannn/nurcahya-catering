package com.uts.nurcahyacatering.ui.order

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.repository.OrderRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch

class OrderDetailViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _order = MutableLiveData<Resource<Order>>()
    val order: LiveData<Resource<Order>> = _order

    private val _cancelResult = MutableLiveData<Resource<Unit>?>()
    val cancelResult: LiveData<Resource<Unit>?> = _cancelResult

    private val _statusResult = MutableLiveData<Resource<Order>?>()
    val statusResult: LiveData<Resource<Order>?> = _statusResult

    fun load(id: Int) {
        _order.value = Resource.Loading
        viewModelScope.launch {
            _order.value = repository.getOrderDetail(id)
        }
    }

    fun cancel(id: Int) {
        _cancelResult.value = Resource.Loading
        viewModelScope.launch {
            _cancelResult.value = repository.cancelOrder(id)
        }
    }

    fun updateStatus(id: Int, nextStatus: String) {
        _statusResult.value = Resource.Loading
        viewModelScope.launch {
            _statusResult.value = repository.updateOrderStatus(id, nextStatus)
        }
    }

    fun clearCancelResult() { _cancelResult.value = null }
    fun clearStatusResult() { _statusResult.value = null }

    companion object {
        val Factory = viewModelFactory {
            initializer { OrderDetailViewModel(cateringApp.orderRepository) }
        }
    }
}
