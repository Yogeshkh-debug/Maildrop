package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GuerrillaAddressResponse(
    @Json(name = "email_addr") val emailAddr: String = "",
    @Json(name = "email_timestamp") val emailTimestamp: Long = 0L,
    @Json(name = "alias") val alias: String = "",
    @Json(name = "sid_token") val sidToken: String = ""
)

@JsonClass(generateAdapter = true)
data class GuerrillaCheckResponse(
    @Json(name = "list") val list: List<GuerrillaMessageSummaryDto> = emptyList(),
    @Json(name = "count") val count: String = "0",
    @Json(name = "email") val email: String = "",
    @Json(name = "sid_token") val sidToken: String = ""
)

@JsonClass(generateAdapter = true)
data class GuerrillaMessageSummaryDto(
    @Json(name = "mail_id") val mailId: String = "",
    @Json(name = "mail_from") val mailFrom: String = "",
    @Json(name = "mail_subject") val mailSubject: String = "",
    @Json(name = "mail_excerpt") val mailExcerpt: String = "",
    @Json(name = "mail_timestamp") val mailTimestamp: String = "0",
    @Json(name = "mail_read") val mailRead: String = "0",
    @Json(name = "mail_date") val mailDate: String = ""
)

@JsonClass(generateAdapter = true)
data class GuerrillaFetchResponse(
    @Json(name = "mail_id") val mailId: String = "",
    @Json(name = "mail_from") val mailFrom: String = "",
    @Json(name = "mail_recipient") val mailRecipient: String = "",
    @Json(name = "mail_subject") val mailSubject: String = "",
    @Json(name = "mail_body") val mailBody: String = "",
    @Json(name = "mail_timestamp") val mailTimestamp: String = "0"
)
