package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MailTmApi {

    @Headers("Accept: application/ld+json")
    @GET("domains")
    suspend fun getDomains(@Query("page") page: Int = 1): Response<DomainCollectionResponse>

    @Headers("Accept: application/json", "Content-Type: application/json")
    @POST("accounts")
    suspend fun createAccount(@Body request: CredentialsRequest): Response<AccountResponse>

    @Headers("Accept: application/json", "Content-Type: application/json")
    @POST("token")
    suspend fun getToken(@Body request: CredentialsRequest): Response<TokenResponse>

    @Headers("Accept: application/ld+json")
    @GET("messages")
    suspend fun getMessages(
        @Header("Authorization") bearerToken: String,
        @Query("page") page: Int = 1
    ): Response<MessageCollectionResponse>

    @Headers("Accept: application/json")
    @GET("messages/{id}")
    suspend fun getMessageDetail(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String
    ): Response<MessageDetailDto>

    @Headers("Accept: application/json", "Content-Type: application/merge-patch+json")
    @PATCH("messages/{id}")
    suspend fun markMessageSeen(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String,
        @Body body: MarkSeenRequest = MarkSeenRequest(seen = true)
    ): Response<Unit>

    @DELETE("messages/{id}")
    suspend fun deleteMessage(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String
    ): Response<Unit>

    @DELETE("accounts/{id}")
    suspend fun deleteAccount(
        @Header("Authorization") bearerToken: String,
        @Path("id") accountId: String
    ): Response<Unit>
}
