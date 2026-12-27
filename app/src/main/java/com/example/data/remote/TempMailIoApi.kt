package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface TempMailIoApi {

    @Headers("Accept: application/json")
    @GET("domains")
    suspend fun getDomains(): Response<TempMailIoDomainsResponse>

    @Headers("Accept: application/json", "Content-Type: application/json")
    @POST("email/new")
    suspend fun createInbox(@Body request: TempMailIoCreateRequest): Response<TempMailIoCreateResponse>

    @Headers("Accept: application/json")
    @GET("email/{email}/messages")
    suspend fun getMessages(@Path("email") email: String): Response<List<TempMailIoMessageDto>>

    @Headers("Accept: application/json", "Content-Type: application/json")
    @HTTP(method = "DELETE", path = "email/{email}", hasBody = true)
    suspend fun deleteInbox(
        @Path("email") email: String,
        @Body body: TempMailIoDeleteInboxRequest
    ): Response<Unit>

    @DELETE("message/{id}")
    suspend fun deleteMessage(@Path("id") messageId: String): Response<Unit>
}
