package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TempAccountDao {
    @Query("SELECT * FROM temp_accounts ORDER BY isActive DESC, createdAt DESC")
    fun observeAll(): Flow<List<TempAccountEntity>>

    @Query("SELECT * FROM temp_accounts WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<TempAccountEntity?>

    @Query("SELECT * FROM temp_accounts WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): TempAccountEntity?

    @Query("SELECT * FROM temp_accounts")
    suspend fun getAll(): List<TempAccountEntity>

    @Query("SELECT * FROM temp_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TempAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: TempAccountEntity)

    @Query("UPDATE temp_accounts SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE temp_accounts SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: String)

    @Transaction
    suspend fun setActiveAccount(id: String) {
        clearActiveFlags()
        markActive(id)
    }

    @Query("UPDATE temp_accounts SET jwtToken = :token WHERE id = :id")
    suspend fun updateToken(id: String, token: String)

    @Query("UPDATE temp_accounts SET label = :label WHERE id = :id")
    suspend fun updateLabel(id: String, label: String)

    @Query("UPDATE temp_accounts SET expiresAt = :expiresAt WHERE id = :id")
    suspend fun updateExpiry(id: String, expiresAt: Long?)

    @Query("UPDATE temp_accounts SET isSaved = :isSaved, savedAt = :savedAt WHERE id = :id")
    suspend fun setSaved(id: String, isSaved: Boolean, savedAt: Long?)

    @Query("DELETE FROM temp_accounts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM temp_accounts")
    suspend fun deleteAll()
}

@Dao
interface EmailMessageDao {
    @Query("SELECT * FROM email_messages WHERE accountId = :accountId ORDER BY receivedAt DESC")
    fun observeForAccount(accountId: String): Flow<List<EmailMessageEntity>>

    @Query("SELECT * FROM email_messages WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<EmailMessageEntity?>

    @Query("SELECT * FROM email_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EmailMessageEntity?

    @Query("SELECT id FROM email_messages WHERE accountId = :accountId")
    suspend fun getMessageIdsForAccount(accountId: String): List<String>

    @Query("SELECT accountId, COUNT(*) as count FROM email_messages WHERE isRead = 0 GROUP BY accountId")
    fun observeUnreadCounts(): Flow<List<UnreadCountTuple>>

    @Query("SELECT COUNT(*) FROM email_messages")
    fun observeTotalCachedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<EmailMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: EmailMessageEntity)

    @Query("UPDATE email_messages SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("DELETE FROM email_messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM email_messages WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("DELETE FROM email_messages")
    suspend fun deleteAll()
}

data class UnreadCountTuple(
    val accountId: String,
    val count: Int
)

@Dao
interface GmailAliasDao {
    @Query("SELECT * FROM gmail_aliases ORDER BY isFavorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<GmailAliasEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alias: GmailAliasEntity): Long

    @Query("UPDATE gmail_aliases SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE gmail_aliases SET notes = :notes, siteTag = :siteTag WHERE id = :id")
    suspend fun updateDetails(id: Long, siteTag: String, notes: String)

    @Query("DELETE FROM gmail_aliases WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM gmail_aliases")
    suspend fun deleteAll()
}
