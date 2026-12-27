package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "temp_accounts")
data class TempAccountEntity(
    @PrimaryKey val id: String,
    val address: String,
    val password: String,
    val jwtToken: String,
    val domain: String,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val isActive: Boolean = false,
    val isSaved: Boolean = false,
    val savedAt: Long? = null
)

@Entity(
    tableName = "email_messages",
    foreignKeys = [
        ForeignKey(
            entity = TempAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index("receivedAt")]
)
data class EmailMessageEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val senderName: String,
    val senderAddress: String,
    val subject: String,
    val intro: String,
    val textBody: String,
    val htmlBody: String,
    val extractedOtp: String? = null,
    val receivedAt: Long,
    val isRead: Boolean = false,
    val isBodyCached: Boolean = false,
    val trackersBlockedCount: Int = 0,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "gmail_aliases",
    indices = [Index(value = ["aliasAddress"], unique = true)]
)
data class GmailAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val baseGmail: String,
    val aliasAddress: String,
    val aliasType: String, // "PLUS" or "DOT"
    val siteTag: String,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
