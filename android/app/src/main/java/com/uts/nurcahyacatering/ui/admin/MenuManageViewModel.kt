package com.uts.nurcahyacatering.ui.admin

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

class MenuManageViewModel(private val repository: MenuRepository) : ViewModel() {

    private val _menus = MutableLiveData<Resource<List<Menu>>>()
    val menus: LiveData<Resource<List<Menu>>> = _menus

    private val _deleteResult = MutableLiveData<Resource<Unit>?>()
    val deleteResult: LiveData<Resource<Unit>?> = _deleteResult

    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        _menus.value = Resource.Loading
        loadJob = viewModelScope.launch {
            _menus.value = repository.getMenus()
        }
    }

    fun delete(id: Int) {
        _deleteResult.value = Resource.Loading
        viewModelScope.launch {
            _deleteResult.value = repository.deleteMenu(id)
        }
    }

    fun clearDeleteResult() { _deleteResult.value = null }

    companion object {
        val Factory = viewModelFactory {
            initializer { MenuManageViewModel(cateringApp.menuRepository) }
        }
    }
}
