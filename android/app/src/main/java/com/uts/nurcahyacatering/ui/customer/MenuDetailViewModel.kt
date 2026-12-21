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
import kotlinx.coroutines.launch

class MenuDetailViewModel(private val repository: MenuRepository) : ViewModel() {

    private val _menu = MutableLiveData<Resource<Menu>>()
    val menu: LiveData<Resource<Menu>> = _menu

    fun load(id: Int) {
        _menu.value = Resource.Loading
        viewModelScope.launch {
            _menu.value = repository.getMenuDetail(id)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MenuDetailViewModel(cateringApp.menuRepository) }
        }
    }
}
