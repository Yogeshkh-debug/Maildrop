package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface MeowMailApi {

    @Headers("Accept: application/json")
    @GET("domains")
    suspend fun getDomains(): Response<MeowDomainsResponse>

    @Headers("Accept: application/json", "Content-Type: application/json")
    @POST("inboxes")
    suspend fun createInbox(@Body request: MeowInboxRequest): Response<MeowInboxResponse>

    @Headers("Accept: application/json")
    @GET("inboxes/{address}/emails")
    suspend fun getEmails(@Path("address") address: String): Response<MeowEmailsResponse>

    @Headers("Accept: application/json")
    @GET("emails/{id}")
    suspend fun getEmailDetail(@Path("id") emailId: String): Response<MeowEmailDetailResponse>

    @DELETE("emails/{id}")
    suspend fun deleteEmail(@Path("id") emailId: String): Response<Unit>

    @DELETE("inboxes/{address}/emails")
    suspend fun purgeInbox(@Path("address") address: String): Response<Unit>
}
