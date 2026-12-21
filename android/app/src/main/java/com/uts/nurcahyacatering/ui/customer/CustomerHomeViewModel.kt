package com.uts.nurcahyacatering.ui.customer

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.repository.MenuRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class CustomerHomeViewModel(private val repository: MenuRepository) : ViewModel() {

    private val _menus = MutableLiveData<Resource<List<Menu>>>()
    val menus: LiveData<Resource<List<Menu>>> = _menus

    private var loadJob: Job? = null
    private var currentQuery: String = ""

    fun load(query: String = currentQuery) {
        currentQuery = query
        _menus.value = Resource.Loading
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _menus.value = repository.getMenus(search = query)
        }
    }

    fun refresh() = load(currentQuery)

    companion object {
        val Factory = viewModelFactory {
            initializer { CustomerHomeViewModel(cateringApp.menuRepository) }
        }
    }
}
