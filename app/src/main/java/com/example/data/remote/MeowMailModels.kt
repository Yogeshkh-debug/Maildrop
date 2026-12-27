package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MeowDomainsResponse(
    @Json(name = "data") val data: List<MeowDomainDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MeowDomainDto(
    @Json(name = "domain") val domain: String,
    @Json(name = "random_subdomains") val randomSubdomains: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MeowInboxRequest(
    @Json(name = "local_part") val localPart: String? = null,
    @Json(name = "domain") val domain: String? = null
)

@JsonClass(generateAdapter = true)
data class MeowInboxResponse(
    @Json(name = "data") val data: MeowInboxDto? = null
)

@JsonClass(generateAdapter = true)
data class MeowInboxDto(
    @Json(name = "domain") val domain: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "local_part") val localPart: String = "",
    @Json(name = "email_ttl_seconds") val emailTtlSeconds: Int = 3600
)

@JsonClass(generateAdapter = true)
data class MeowEmailsResponse(
    @Json(name = "data") val data: List<MeowEmailSummaryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MeowEmailSummaryDto(
    @Json(name = "id") val id: String,
    @Json(name = "address") val address: String = "",
    @Json(name = "sender") val sender: String? = null,
    @Json(name = "mailed_by") val mailedBy: String? = null,
    @Json(name = "subject") val subject: String? = null,
    @Json(name = "has_attachments") val hasAttachments: Boolean = false,
    @Json(name = "received_at") val receivedAt: String = "",
    @Json(name = "expires_at") val expiresAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MeowEmailDetailResponse(
    @Json(name = "data") val data: MeowEmailDetailDto? = null
)

@JsonClass(generateAdapter = true)
data class MeowEmailDetailDto(
    @Json(name = "id") val id: String,
    @Json(name = "address") val address: String = "",
    @Json(name = "sender") val sender: String? = null,
    @Json(name = "mailed_by") val mailedBy: String? = null,
    @Json(name = "subject") val subject: String? = null,
    @Json(name = "text_body") val textBody: String? = null,
    @Json(name = "html_body") val htmlBody: String? = null,
    @Json(name = "received_at") val receivedAt: String = "",
    @Json(name = "expires_at") val expiresAt: String = ""
)
