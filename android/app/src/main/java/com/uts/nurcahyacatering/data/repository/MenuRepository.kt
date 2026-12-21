package com.uts.nurcahyacatering.data.repository

import com.uts.nurcahyacatering.data.model.Category
import com.uts.nurcahyacatering.data.model.Menu
import com.uts.nurcahyacatering.data.remote.ApiService
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/** Pintu data untuk fitur Menu (endpoint 9-13) + ambil kategori untuk form. */
class MenuRepository(private val apiService: ApiService) {

    suspend fun getMenus(search: String? = null, categoryId: Int? = null): Resource<List<Menu>> =
        safeApiCall { apiService.getMenus(search?.takeIf { it.isNotBlank() }, categoryId) }

    suspend fun getMenuDetail(id: Int): Resource<Menu> =
        safeApiCall { apiService.getMenuDetail(id) }

    suspend fun getCategories(): Resource<List<Category>> =
        safeApiCall { apiService.getCategories() }

    suspend fun createMenu(
        name: String,
        categoryId: Int,
        pricePerPortion: Int,
        description: String?,
        isAvailable: Boolean,
        imageFile: File?
    ): Resource<Menu> = safeApiCall {
        apiService.createMenu(
            name = textPart(name),
            categoryId = textPart(categoryId.toString()),
            pricePerPortion = textPart(pricePerPortion.toString()),
            description = description?.takeIf { it.isNotBlank() }?.let { textPart(it) },
            isAvailable = textPart(if (isAvailable) "1" else "0"),
            image = imageFile?.let { filePart(it) }
        )
    }

    suspend fun updateMenu(
        id: Int,
        name: String,
        categoryId: Int,
        pricePerPortion: Int,
        description: String?,
        isAvailable: Boolean,
        imageFile: File?
    ): Resource<Menu> = safeApiCall {
        apiService.updateMenu(
            id = id,
            name = textPart(name),
            categoryId = textPart(categoryId.toString()),
            pricePerPortion = textPart(pricePerPortion.toString()),
            description = description?.takeIf { it.isNotBlank() }?.let { textPart(it) },
            isAvailable = textPart(if (isAvailable) "1" else "0"),
            image = imageFile?.let { filePart(it) }
        )
    }

    suspend fun deleteMenu(id: Int): Resource<Unit> = safeApiCall { apiService.deleteMenu(id) }

    private fun textPart(value: String): RequestBody =
        value.toRequestBody("text/plain".toMediaType())

    private fun filePart(file: File): MultipartBody.Part {
        val mime = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val body = file.asRequestBody(mime.toMediaType())
        return MultipartBody.Part.createFormData("image", file.name, body)
    }
}
