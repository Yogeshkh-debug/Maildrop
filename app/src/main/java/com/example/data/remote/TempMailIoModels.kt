package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TempMailIoDomainsResponse(
    @Json(name = "domains") val domains: List<TempMailIoDomainDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TempMailIoDomainDto(
    @Json(name = "name") val name: String,
    @Json(name = "type") val type: String = "public"
)

@JsonClass(generateAdapter = true)
data class TempMailIoCreateRequest(
    @Json(name = "name") val name: String? = null,
    @Json(name = "domain") val domain: String? = null,
    @Json(name = "min_name_length") val minNameLength: Int? = null,
    @Json(name = "max_name_length") val maxNameLength: Int? = null
)

@JsonClass(generateAdapter = true)
data class TempMailIoCreateResponse(
    @Json(name = "email") val email: String = "",
    @Json(name = "token") val token: String = ""
)

@JsonClass(generateAdapter = true)
data class TempMailIoDeleteInboxRequest(
    @Json(name = "token") val token: String
)

@JsonClass(generateAdapter = true)
data class TempMailIoMessageDto(
    @Json(name = "id") val id: String,
    @Json(name = "from") val from: String? = null,
    @Json(name = "to") val to: String? = null,
    @Json(name = "subject") val subject: String? = null,
    @Json(name = "body_text") val bodyText: String? = null,
    @Json(name = "body_html") val bodyHtml: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)
