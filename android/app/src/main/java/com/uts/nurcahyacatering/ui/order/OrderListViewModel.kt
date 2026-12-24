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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OrderListViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _orders = MutableLiveData<Resource<List<Order>>>()
    val orders: LiveData<Resource<List<Order>>> = _orders

    var currentQuery: String = ""
        private set
    var selectedStatus: String? = null
        private set

    private var debounceJob: Job? = null
    private var loadJob: Job? = null

    fun onSearchQueryChanged(query: String) {
        if (query == currentQuery && _orders.value != null) return
        currentQuery = query
        debounceJob?.cancel()
        if (query.isBlank()) {
            fetchOrders()
            return
        }
        debounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            fetchOrders()
        }
    }

    fun submitSearch(query: String) {
        currentQuery = query
        debounceJob?.cancel()
        fetchOrders()
    }

    fun selectStatus(status: String?) {
        if (selectedStatus == status && _orders.value != null) return
        selectedStatus = status
        debounceJob?.cancel()
        fetchOrders()
    }

    fun refresh() {
        debounceJob?.cancel()
        fetchOrders()
    }

    private fun fetchOrders() {
        loadJob?.cancel()
        val querySnapshot = currentQuery
        val statusSnapshot = selectedStatus
        _orders.value = Resource.Loading
        loadJob = viewModelScope.launch {
            _orders.value = repository.getOrders(
                search = querySnapshot,
                status = statusSnapshot
            )
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 350L

        val Factory = viewModelFactory {
            initializer { OrderListViewModel(cateringApp.orderRepository) }
        }
    }
}
