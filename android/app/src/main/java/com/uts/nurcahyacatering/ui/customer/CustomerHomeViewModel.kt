package com.uts.nurcahyacatering.ui.customer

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CustomerHomeViewModel(private val repository: MenuRepository) : ViewModel() {

    private val _menus = MutableLiveData<Resource<List<Menu>>>()
    val menus: LiveData<Resource<List<Menu>>> = _menus

    private val _categories = MutableLiveData<List<Category>>(emptyList())
    val categories: LiveData<List<Category>> = _categories

    var currentQuery: String = ""
        private set
    var selectedCategoryId: Int? = null
        private set

    private var debounceJob: Job? = null
    private var loadJob: Job? = null
    private var categoryJob: Job? = null

    /** Dipanggil saat teks pencarian diketik (pakai debounce agar tidak membanjiri API). */
    fun onSearchQueryChanged(query: String, debounceMs: Long = SEARCH_DEBOUNCE_MS) {
        if (query == currentQuery && _menus.value != null) return
        currentQuery = query
        debounceJob?.cancel()
        if (debounceMs <= 0L || query.isBlank()) {
            fetchMenus()
            return
        }
        debounceJob = viewModelScope.launch {
            delay(debounceMs)
            fetchMenus()
        }
    }

    /** Dipanggil saat tombol Search di keyboard ditekan (langsung muat tanpa menunggu debounce). */
    fun submitSearch(query: String) {
        currentQuery = query
        debounceJob?.cancel()
        fetchMenus()
    }

    /** Pilih filter kategori (`null` = Semua). */
    fun selectCategory(categoryId: Int?) {
        if (selectedCategoryId == categoryId && _menus.value != null) return
        selectedCategoryId = categoryId
        debounceJob?.cancel()
        fetchMenus()
    }

    /** Muat ulang daftar menu (dan kategori bila sebelumnya belum termuat). */
    fun refresh() {
        debounceJob?.cancel()
        loadCategoriesIfNeeded()
        fetchMenus()
    }

    private fun loadCategoriesIfNeeded() {
        if (!_categories.value.isNullOrEmpty() || categoryJob?.isActive == true) return
        categoryJob = viewModelScope.launch {
            val result = repository.getCategories()
            if (result is Resource.Success) {
                // Menu kategori "Tambahan" hanya tampil sebagai add-ons di form pesanan nasi kotak
                _categories.value = result.data.filterNot { it.name.equals("Tambahan", ignoreCase = true) }
            }
        }
    }

    private fun fetchMenus() {
        loadJob?.cancel()
        val querySnapshot = currentQuery
        val categorySnapshot = selectedCategoryId
        _menus.value = Resource.Loading
        loadJob = viewModelScope.launch {
            val result = repository.getMenus(
                search = querySnapshot,
                categoryId = categorySnapshot
            )
            _menus.value = when (result) {
                is Resource.Success -> Resource.Success(result.data.filterNot { it.isAddon })
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 350L

        val Factory = viewModelFactory {
            initializer { CustomerHomeViewModel(cateringApp.menuRepository) }
        }
    }
}
