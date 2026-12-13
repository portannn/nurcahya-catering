package com.uts.nurcahyacatering.ui.admin

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.uts.nurcahyacatering.data.model.Dashboard
import com.uts.nurcahyacatering.data.model.Schedule
import com.uts.nurcahyacatering.data.repository.DashboardRepository
import com.uts.nurcahyacatering.utils.Month
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.cateringApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * State layar Dashboard admin: ringkasan, bulan yang dipilih, dan jadwalnya.
 * Setiap ada perubahan, daftar disusun ulang (buildDashboardItems) lalu dikirim ke Activity.
 */
class DashboardViewModel(private val repository: DashboardRepository) : ViewModel() {

    private var month = Month.now()
    private var summary: Resource<Dashboard> = Resource.Loading
    private var schedule: Resource<Schedule> = Resource.Loading

    private var summaryJob: Job? = null
    private var scheduleJob: Job? = null

    private val _items = MutableLiveData<List<DashboardItem>>()
    val items: LiveData<List<DashboardItem>> = _items

    /** Ambil ulang semuanya. Data lama tetap tampil selama data baru diambil (tidak berkedip). */
    fun refresh() {
        loadSummary()
        loadSchedule()
    }

    fun previousMonth() = changeMonth(-1)

    fun nextMonth() = changeMonth(1)

    private fun changeMonth(delta: Int) {
        month = month.plus(delta)
        schedule = Resource.Loading // jadwal bulan lama tidak boleh tampil di judul bulan baru
        loadSchedule()
    }

    private fun loadSummary() {
        if (summary !is Resource.Success) summary = Resource.Loading
        publish()
        summaryJob?.cancel()
        summaryJob = viewModelScope.launch {
            summary = repository.getSummary()
            publish()
        }
    }

    private fun loadSchedule() {
        if (schedule !is Resource.Success) schedule = Resource.Loading
        publish()
        // Batalkan request bulan sebelumnya supaya jawaban yang telat tidak menimpa bulan sekarang
        scheduleJob?.cancel()
        scheduleJob = viewModelScope.launch {
            schedule = repository.getSchedule(month.toApiValue())
            publish()
        }
    }

    private fun publish() {
        _items.value = buildDashboardItems(summary, month, schedule)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DashboardViewModel(cateringApp.dashboardRepository) }
        }
    }
}
