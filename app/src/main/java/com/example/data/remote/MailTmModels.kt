package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DomainCollectionResponse(
    @Json(name = "hydra:member") val members: List<DomainDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DomainDto(
    @Json(name = "id") val id: String,
    @Json(name = "domain") val domain: String,
    @Json(name = "isActive") val isActive: Boolean = true,
    @Json(name = "isPrivate") val isPrivate: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CredentialsRequest(
    @Json(name = "address") val address: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class AccountResponse(
    @Json(name = "id") val id: String,
    @Json(name = "address") val address: String,
    @Json(name = "createdAt") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class TokenResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "token") val token: String
)

@JsonClass(generateAdapter = true)
data class MessageCollectionResponse(
    @Json(name = "hydra:member") val members: List<MessageSummaryDto> = emptyList(),
    @Json(name = "hydra:totalItems") val totalItems: Int = 0
)

@JsonClass(generateAdapter = true)
data class EmailParticipantDto(
    @Json(name = "address") val address: String = "",
    @Json(name = "name") val name: String = ""
)

@JsonClass(generateAdapter = true)
data class MessageSummaryDto(
    @Json(name = "id") val id: String,
    @Json(name = "from") val from: EmailParticipantDto = EmailParticipantDto(),
    @Json(name = "subject") val subject: String = "(No subject)",
    @Json(name = "intro") val intro: String = "",
    @Json(name = "seen") val seen: Boolean = false,
    @Json(name = "isDeleted") val isDeleted: Boolean = false,
    @Json(name = "createdAt") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MessageDetailDto(
    @Json(name = "id") val id: String,
    @Json(name = "from") val from: EmailParticipantDto = EmailParticipantDto(),
    @Json(name = "subject") val subject: String = "(No subject)",
    @Json(name = "intro") val intro: String = "",
    @Json(name = "text") val text: String? = null,
    @Json(name = "html") val html: List<String>? = null,
    @Json(name = "seen") val seen: Boolean = false,
    @Json(name = "createdAt") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MarkSeenRequest(
    @Json(name = "seen") val seen: Boolean = true
)
