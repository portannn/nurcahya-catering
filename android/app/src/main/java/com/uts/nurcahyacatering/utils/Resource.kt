package com.uts.nurcahyacatering.utils

/**
 * Status sebuah proses yang mengambil data (biasanya dari API).
 * ViewModel mengirim Resource lewat LiveData, Activity tinggal menampilkan sesuai statusnya:
 *  - Loading : tampilkan ProgressBar
 *  - Success : tampilkan data / pindah layar
 *  - Error   : tampilkan pesan error
 */
sealed class Resource<out T> {
    data object Loading : Resource<Nothing>()
    data class Success<T>(val data: T) : Resource<T>()
    data class Error(val message: String) : Resource<Nothing>()
}
