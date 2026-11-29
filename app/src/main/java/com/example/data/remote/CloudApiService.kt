package com.example.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface CloudApiService {
    @GET
    suspend fun getItems(
        @Url fullUrl: String,
        @Header("Authorization") authorization: String? = null,
        @Header("Accept") accept: String = "application/json"
    ): Response<ResponseBody>

    @POST
    suspend fun createItem(
        @Url fullUrl: String,
        @Body body: RequestBody,
        @Header("Authorization") authorization: String? = null,
        @Header("Accept") accept: String = "application/json"
    ): Response<ResponseBody>

    @DELETE
    suspend fun deleteItem(
        @Url fullUrl: String,
        @Header("Authorization") authorization: String? = null,
        @Header("Accept") accept: String = "application/json"
    ): Response<ResponseBody>
}
