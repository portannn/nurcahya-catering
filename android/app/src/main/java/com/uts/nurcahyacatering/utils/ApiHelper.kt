package com.uts.nurcahyacatering.utils

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.uts.nurcahyacatering.data.model.ApiResponse
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/**
 * Mengambil teks "message" dari body respons error API
 * (mis. { "success": false, "message": "Email atau password salah", "data": null }).
 * Kalau body kosong / bukan format API, dipakai pesan default sesuai kode HTTP.
 */
fun parseErrorMessage(response: Response<*>): String {
    val raw = try {
        response.errorBody()?.string()
    } catch (e: IOException) {
        null
    }
    if (!raw.isNullOrBlank()) {
        try {
            val message = Gson().fromJson(raw, ApiResponse::class.java)?.message
            if (!message.isNullOrBlank()) return message
        } catch (e: JsonParseException) {
            // bukan JSON dari API kita -> jatuh ke pesan default di bawah
        }
    }
    return when (response.code()) {
        401 -> "Sesi berakhir atau data login salah. Silakan login kembali"
        403 -> "Anda tidak memiliki akses ke fitur ini"
        404 -> "Data tidak ditemukan"
        in 500..599 -> "Terjadi kesalahan di server. Coba lagi nanti"
        else -> "Terjadi kesalahan (kode ${response.code()})"
    }
}

/**
 * Menjalankan satu panggilan API dan mengubah hasilnya menjadi Resource.
 * Dipakai di Repository supaya penanganan error tidak diulang-ulang:
 *  - HTTP 2xx            -> Resource.Success(data)
 *  - HTTP 4xx/5xx        -> Resource.Error(pesan dari API)
 *  - tidak ada koneksi   -> Resource.Error("Tidak dapat terhubung ke server...")
 *
 * Contoh: safeApiCall { apiService.getMenus() }
 */
suspend inline fun <reified T> safeApiCall(
    crossinline call: suspend () -> Response<ApiResponse<T>>
): Resource<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            val data = body?.data
            when {
                body?.success == false -> Resource.Error(body.message.ifBlank { "Permintaan gagal" })
                data != null -> Resource.Success(data)
                T::class == Unit::class -> Resource.Success(Unit as T)
                else -> Resource.Error(body?.message ?: "Respons server kosong")
            }
        } else {
            Resource.Error(parseErrorMessage(response))
        }
    } catch (e: CancellationException) {
        throw e // jangan ditelan: coroutine yang dibatalkan harus tetap berhenti
    } catch (e: IOException) {
        Resource.Error("Tidak dapat terhubung ke server. Periksa koneksi dan alamat server")
    } catch (e: Exception) {
        Resource.Error("Terjadi kesalahan: ${e.localizedMessage ?: "tidak diketahui"}")
    }
}
