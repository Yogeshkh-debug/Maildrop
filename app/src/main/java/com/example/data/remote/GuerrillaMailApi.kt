package com.example.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Free, zero-API-key Guerrilla Mail public JSON API client.
 * Docs: https://www.guerrillamail.com/GuerrillaMailAPI.html
 */
interface GuerrillaMailApi {

    @GET("ajax.php")
    suspend fun getEmailAddress(
        @Query("f") fn: String = "get_email_address",
        @Query("site") site: String? = null,
        @Query("ip") ip: String = "127.0.0.1",
        @Query("agent") agent: String = "MaildropAndroid"
    ): Response<GuerrillaAddressResponse>

    @GET("ajax.php")
    suspend fun setEmailUser(
        @Query("f") fn: String = "set_email_user",
        @Query("email_user") emailUser: String,
        @Query("sid_token") sidToken: String,
        @Query("site") site: String? = null,
        @Query("ip") ip: String = "127.0.0.1",
        @Query("agent") agent: String = "MaildropAndroid"
    ): Response<GuerrillaAddressResponse>

    @GET("ajax.php")
    suspend fun checkEmail(
        @Query("f") fn: String = "check_email",
        @Query("seq") seq: String = "0",
        @Query("sid_token") sidToken: String,
        @Query("ip") ip: String = "127.0.0.1",
        @Query("agent") agent: String = "MaildropAndroid"
    ): Response<GuerrillaCheckResponse>

    @GET("ajax.php")
    suspend fun fetchEmail(
        @Query("f") fn: String = "fetch_email",
        @Query("email_id") emailId: String,
        @Query("sid_token") sidToken: String,
        @Query("ip") ip: String = "127.0.0.1",
        @Query("agent") agent: String = "MaildropAndroid"
    ): Response<GuerrillaFetchResponse>

    @GET("ajax.php")
    suspend fun deleteEmails(
        @Query("f") fn: String = "del_email",
        @Query("email_ids[]") emailId: String,
        @Query("sid_token") sidToken: String,
        @Query("ip") ip: String = "127.0.0.1",
        @Query("agent") agent: String = "MaildropAndroid"
    ): Response<Unit>
}
