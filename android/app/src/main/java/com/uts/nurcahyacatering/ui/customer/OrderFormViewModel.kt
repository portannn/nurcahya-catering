package com.uts.nurcahyacatering.ui.customer

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.CreateOrderRequest
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.model.Order
import com.uts.nurcahyacatering.data.repository.MenuRepository
import com.uts.nurcahyacatering.data.repository.OrderRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch

class OrderFormViewModel(
    private val orderRepository: OrderRepository,
    private val menuRepository: MenuRepository
) : ViewModel() {

    private val _selectedMenu = MutableLiveData<Resource<Menu>>()
    val selectedMenu: LiveData<Resource<Menu>> = _selectedMenu

    private val _addons = MutableLiveData<List<Menu>>(emptyList())
    val addons: LiveData<List<Menu>> = _addons

    private val _existingOrder = MutableLiveData<Resource<Order>>()
    val existingOrder: LiveData<Resource<Order>> = _existingOrder

    private val _submitResult = MutableLiveData<Resource<Order>>()
    val submitResult: LiveData<Resource<Order>> = _submitResult

    fun loadSelectedMenu(menuId: Int) {
        _selectedMenu.value = Resource.Loading
        viewModelScope.launch {
            _selectedMenu.value = menuRepository.getMenuDetail(menuId)
        }
    }

    fun loadAddons() {
        viewModelScope.launch {
            val result = menuRepository.getMenus()
            if (result is Resource.Success) {
                _addons.value = result.data.filter { it.available && it.isAddon }
            }
        }
    }

    fun loadOrder(orderId: Int) {
        _existingOrder.value = Resource.Loading
        viewModelScope.launch {
            _existingOrder.value = orderRepository.getOrderDetail(orderId)
        }
    }

    fun submit(orderId: Int?, request: CreateOrderRequest) {
        _submitResult.value = Resource.Loading
        viewModelScope.launch {
            _submitResult.value = if (orderId == null) {
                orderRepository.createOrder(request)
            } else {
                orderRepository.updateOrder(orderId, request)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { OrderFormViewModel(cateringApp.orderRepository, cateringApp.menuRepository) }
        }
    }
}
