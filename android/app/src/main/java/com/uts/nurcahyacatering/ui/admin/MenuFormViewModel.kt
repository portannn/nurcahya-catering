package com.uts.nurcahyacatering.ui.admin

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.Category
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.repository.MenuRepository
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.launch
import java.io.File

class MenuFormViewModel(private val repository: MenuRepository) : ViewModel() {

    private val _categories = MutableLiveData<Resource<List<Category>>>()
    val categories: LiveData<Resource<List<Category>>> = _categories

    private val _menu = MutableLiveData<Resource<Menu>>()
    val menu: LiveData<Resource<Menu>> = _menu

    private val _saveResult = MutableLiveData<Resource<Menu>>()
    val saveResult: LiveData<Resource<Menu>> = _saveResult

    fun loadCategories() {
        _categories.value = Resource.Loading
        viewModelScope.launch { _categories.value = repository.getCategories() }
    }

    fun loadMenu(id: Int) {
        _menu.value = Resource.Loading
        viewModelScope.launch { _menu.value = repository.getMenuDetail(id) }
    }

    fun save(
        id: Int?,
        name: String,
        categoryId: Int,
        pricePerPortion: Int,
        description: String?,
        isAvailable: Boolean,
        imageFile: File?
    ) {
        _saveResult.value = Resource.Loading
        viewModelScope.launch {
            _saveResult.value = if (id == null) {
                repository.createMenu(name, categoryId, pricePerPortion, description, isAvailable, imageFile)
            } else {
                repository.updateMenu(id, name, categoryId, pricePerPortion, description, isAvailable, imageFile)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MenuFormViewModel(cateringApp.menuRepository) }
        }
    }
}
