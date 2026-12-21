package com.uts.nurcahyacatering

import com.uts.nurcahyacatering.data.model.ApiResponse
import com.uts.nurcahyacatering.utils.Resource
import com.uts.nurcahyacatering.utils.safeApiCall
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ApiHelperTest {

    @Test
    fun safeApiCall_unitDenganDataNullDianggapSukses() = runBlocking {
        val result: Resource<Unit> = safeApiCall {
            Response.success(ApiResponse(success = true, message = "Menu berhasil dihapus", data = null))
        }
        assertTrue(result is Resource.Success)
    }

    @Test
    fun safeApiCall_nonUnitDenganDataNullDianggapError() = runBlocking {
        val result: Resource<String> = safeApiCall {
            Response.success(ApiResponse(success = true, message = "Respons kosong", data = null))
        }
        assertEquals(Resource.Error("Respons kosong"), result)
    }

    @Test
    fun safeApiCall_httpErrorMembacaPesanJsonApi() = runBlocking {
        val body = """{"success":false,"message":"Menu sudah pernah dipesan","data":null}"""
            .toResponseBody("application/json".toMediaType())
        val result: Resource<Unit> = safeApiCall {
            Response.error(409, body)
        }
        assertEquals(Resource.Error("Menu sudah pernah dipesan"), result)
    }
}
