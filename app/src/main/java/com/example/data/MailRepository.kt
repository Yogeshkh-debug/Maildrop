package com.example.data

import com.example.data.local.AppPreferences
import com.example.data.local.EmailMessageDao
import com.example.data.local.EmailMessageEntity
import com.example.data.local.GmailAliasDao
import com.example.data.local.GmailAliasEntity
import com.example.data.local.TempAccountDao
import com.example.data.local.TempAccountEntity
import com.example.data.local.UnreadCountTuple
import com.example.data.remote.CredentialsRequest
import com.example.data.remote.GuerrillaMailApi
import com.example.data.remote.MailTmApi
import com.example.data.remote.MeowInboxRequest
import com.example.data.remote.MeowMailApi
import com.example.data.remote.TempMailConfigHolder
import com.example.data.remote.TempMailIoApi
import com.example.data.remote.TempMailIoCreateRequest
import com.example.data.remote.TempMailIoDeleteInboxRequest
import com.example.domain.HtmlSanitizer
import com.example.domain.OtpExtractor
import com.example.domain.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import kotlin.math.abs

sealed class SyncResult {
    data class Success(val newMessages: List<EmailMessageEntity>) : SyncResult()
    data class Error(val message: String, val isOffline: Boolean = false) : SyncResult()
}

class MailRepository(
    private val api: MailTmApi,
    private val mailGwApi: MailTmApi? = null,
    private val meowMailApi: MeowMailApi? = null,
    private val tempMailIoApi: TempMailIoApi? = null,
    private val guerrillaMailApi: GuerrillaMailApi? = null,
    private val accountDao: TempAccountDao,
    private val messageDao: EmailMessageDao,
    private val aliasDao: GmailAliasDao
) {
    private val secureRandom = SecureRandom()

    val accountsFlow: Flow<List<TempAccountEntity>> = accountDao.observeAll()
    val activeAccountFlow: Flow<TempAccountEntity?> = accountDao.observeActive()
    val unreadCountsFlow: Flow<List<UnreadCountTuple>> = messageDao.observeUnreadCounts()
    val totalCachedMessagesFlow: Flow<Int> = messageDao.observeTotalCachedCount()
    val aliasesFlow: Flow<List<GmailAliasEntity>> = aliasDao.observeAll()

    fun observeMessages(accountId: String): Flow<List<EmailMessageEntity>> =
        messageDao.observeForAccount(accountId)

    fun observeMessage(messageId: String): Flow<EmailMessageEntity?> =
        messageDao.observeById(messageId)

    suspend fun getActiveAccount(): TempAccountEntity? = accountDao.getActive()

    suspend fun getAllAccounts(): List<TempAccountEntity> = accountDao.getAll()

    private fun isCustomBaseUrl(): Boolean {
        val current = TempMailConfigHolder.customBaseUrl.trim().trimEnd('/')
        val defaultUrl = AppPreferences.DEFAULT_API_BASE_URL.trimEnd('/')
        return current.isNotBlank() && !current.equals(defaultUrl, ignoreCase = true)
    }

    private fun TempAccountEntity.isMeowMail(): Boolean =
        password == PROVIDER_MEOWMAIL

    private fun TempAccountEntity.isTempMailIo(): Boolean =
        password == PROVIDER_TEMPMAIL_IO

    private fun TempAccountEntity.isMailGw(): Boolean =
        id.startsWith(PREFIX_MAIL_GW)

    private fun TempAccountEntity.isGuerrilla(): Boolean =
        password == PROVIDER_GUERRILLA

    private suspend fun fetchMailTmDomainsOrEmpty(): List<String> {
        return runCatching {
            val response = api.getDomains()
            if (!response.isSuccessful) emptyList()
            else response.body()?.members
                ?.filter { it.isActive && !it.isPrivate }
                ?.map { it.domain }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchMailGwDomainsOrEmpty(): List<String> {
        val gw = mailGwApi ?: return emptyList()
        return runCatching {
            val response = gw.getDomains()
            if (!response.isSuccessful) emptyList()
            else response.body()?.members
                ?.filter { it.isActive && !it.isPrivate }
                ?.map { it.domain }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchMeowMailDomainsOrEmpty(): List<String> {
        val meow = meowMailApi ?: return emptyList()
        return runCatching {
            val response = meow.getDomains()
            if (!response.isSuccessful) emptyList()
            else response.body()?.data?.map { it.domain }?.filter { it.isNotBlank() }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchTempMailIoDomainsOrEmpty(): List<String> {
        val tmIo = tempMailIoApi ?: return emptyList()
        return runCatching {
            val response = tmIo.getDomains()
            if (!response.isSuccessful) emptyList()
            else response.body()?.domains
                ?.filter { it.type.equals("public", ignoreCase = true) && it.name.isNotBlank() }
                ?.map { it.name }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    private data class ProviderDomains(
        val mailTm: List<String>,
        val mailGw: List<String>,
        val tempMailIo: List<String>,
        val meow: List<String>,
        val guerrilla: List<String>
    ) {
        val combined: List<String>
            get() {
                val merged = LinkedHashSet<String>()
                merged.addAll(mailTm)
                merged.addAll(mailGw)
                val maxIdx = maxOf(tempMailIo.size, meow.size, guerrilla.size)
                for (i in 0 until maxIdx) {
                    if (i < tempMailIo.size) merged.add(tempMailIo[i])
                    if (i < guerrilla.size) merged.add(guerrilla[i])
                    if (i < meow.size) merged.add(meow[i])
                }
                return merged.toList()
            }
    }

    private suspend fun fetchAllProviderDomains(): ProviderDomains = coroutineScope {
        val dMailTm = async { fetchMailTmDomainsOrEmpty() }
        val dMailGw = async { fetchMailGwDomainsOrEmpty() }
        val dTempIo = async { fetchTempMailIoDomainsOrEmpty() }
        val dMeow = async { fetchMeowMailDomainsOrEmpty() }
        val gmDomains = if (guerrillaMailApi != null) GUERRILLA_DOMAINS else emptyList()
        ProviderDomains(
            mailTm = dMailTm.await(),
            mailGw = dMailGw.await(),
            tempMailIo = dTempIo.await(),
            meow = dMeow.await(),
            guerrilla = gmDomains
        )
    }

    suspend fun fetchAvailableDomains(): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (isCustomBaseUrl()) {
                val response = api.getDomains()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Could not load email domains (${response.code()})")
                }
                val domains = response.body()?.members
                    ?.filter { it.isActive && !it.isPrivate }
                    ?.map { it.domain }
                    .orEmpty()
                if (domains.isEmpty()) {
                    throw IllegalStateException("No active disposable domains available right now.")
                }
                return@runCatching domains
            }

            val all = fetchAllProviderDomains().combined
            if (all.isEmpty()) {
                throw IllegalStateException("No active disposable domains available right now.")
            }
            all
        }
    }

    suspend fun createTempAccount(
        customUsername: String? = null,
        preferredDomain: String? = null,
        label: String = "",
        expiryHours: Int = 24,
        usernamePrefix: String? = null
    ): Result<TempAccountEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanCustom = customUsername
                ?.trim()
                ?.lowercase()
                ?.replace(Regex("""[^a-z0-9._-]"""), "")
                ?.trim('.', '-', '_')
                ?.takeIf { it.length >= 3 }

            if (isCustomBaseUrl()) {
                val mailTmDomains = fetchMailTmDomainsOrEmpty()
                if (mailTmDomains.isEmpty()) {
                    throw IllegalStateException("No active disposable domains on custom server.")
                }
                val domain = if (!preferredDomain.isNullOrBlank() && preferredDomain in mailTmDomains) {
                    preferredDomain
                } else {
                    mailTmDomains.first()
                }
                return@runCatching createMailTmAccount(domain, cleanCustom, label, expiryHours, usernamePrefix)
            }

            val pools = fetchAllProviderDomains()
            val allDomains = pools.combined
            if (allDomains.isEmpty()) {
                throw IllegalStateException("Mail servers are currently unreachable. Please check your connection.")
            }

            val chosenDomain = if (!preferredDomain.isNullOrBlank() && preferredDomain in allDomains) {
                preferredDomain
            } else {
                allDomains[secureRandom.nextInt(allDomains.size)]
            }

            return@runCatching when (chosenDomain) {
                in pools.mailTm -> createMailTmAccount(chosenDomain, cleanCustom, label, expiryHours, usernamePrefix)
                in pools.mailGw -> createHydraAccount(
                    targetApi = mailGwApi ?: api,
                    idPrefix = PREFIX_MAIL_GW,
                    domain = chosenDomain,
                    cleanCustom = cleanCustom,
                    label = label,
                    expiryHours = expiryHours,
                    usernamePrefix = usernamePrefix
                )
                in pools.tempMailIo -> createTempMailIoAccount(chosenDomain, cleanCustom, label, expiryHours, usernamePrefix)
                in pools.guerrilla -> createGuerrillaAccount(chosenDomain, cleanCustom, label, expiryHours, usernamePrefix)
                else -> createMeowMailAccount(chosenDomain, cleanCustom, label, expiryHours, usernamePrefix)
            }
        }
    }

    private suspend fun createMailTmAccount(
        domain: String,
        cleanCustom: String?,
        label: String,
        expiryHours: Int,
        usernamePrefix: String?
    ): TempAccountEntity = createHydraAccount(
        targetApi = api,
        idPrefix = "",
        domain = domain,
        cleanCustom = cleanCustom,
        label = label,
        expiryHours = expiryHours,
        usernamePrefix = usernamePrefix
    )

    private suspend fun createHydraAccount(
        targetApi: MailTmApi,
        idPrefix: String,
        domain: String,
        cleanCustom: String?,
        label: String,
        expiryHours: Int,
        usernamePrefix: String?
    ): TempAccountEntity {
        val localPart = cleanCustom ?: generateReadableUsername(usernamePrefix)
        val address = "$localPart@$domain"
        val password = generateStrongPassword()

        val createResp = targetApi.createAccount(CredentialsRequest(address, password))
        if (!createResp.isSuccessful) {
            val hint = when (createResp.code()) {
                422 -> "Address already taken — try another name."
                429 -> "Rate limit reached — wait a few seconds and retry."
                else -> "Could not create inbox (HTTP ${createResp.code()})."
            }
            throw IllegalStateException(hint)
        }
        val accountDto = createResp.body()
            ?: throw IllegalStateException("Empty response from mail server.")

        val tokenResp = targetApi.getToken(CredentialsRequest(address, password))
        if (!tokenResp.isSuccessful) {
            throw IllegalStateException("Account created, but authentication failed (${tokenResp.code()}).")
        }
        val token = tokenResp.body()?.token
            ?: throw IllegalStateException("Missing auth token from mail server.")

        val now = System.currentTimeMillis()
        val expiresAt = if (expiryHours > 0) now + expiryHours * 3_600_000L else null

        val entity = TempAccountEntity(
            id = "$idPrefix${accountDto.id}",
            address = accountDto.address,
            password = password,
            jwtToken = token,
            domain = domain,
            label = label.trim(),
            createdAt = now,
            expiresAt = expiresAt,
            isActive = true
        )
        accountDao.clearActiveFlags()
        accountDao.upsert(entity)
        return entity
    }

    private suspend fun createTempMailIoAccount(
        domain: String,
        cleanCustom: String?,
        label: String,
        expiryHours: Int,
        usernamePrefix: String?
    ): TempAccountEntity {
        val tmIo = tempMailIoApi
            ?: throw IllegalStateException("Mail backend unavailable.")
        val requestedName = cleanCustom ?: generateReadableUsername(usernamePrefix)
        var resp = tmIo.createInbox(
            TempMailIoCreateRequest(name = requestedName, domain = domain)
        )
        if (!resp.isSuccessful && cleanCustom == null) {
            resp = tmIo.createInbox(
                TempMailIoCreateRequest(minNameLength = 8, maxNameLength = 10, domain = domain)
            )
        }
        if (!resp.isSuccessful) {
            val hint = when (resp.code()) {
                400, 409, 422 -> "Address unavailable or invalid — try another username."
                429 -> "Rate limit reached — wait a few seconds and retry."
                else -> "Could not create inbox (HTTP ${resp.code()})."
            }
            throw IllegalStateException(hint)
        }

        val created = resp.body()
            ?.takeIf { it.email.isNotBlank() }
            ?: throw IllegalStateException("Empty response from mail server.")

        val now = System.currentTimeMillis()
        val expiresAt = if (expiryHours > 0) now + expiryHours * 3_600_000L else null

        val entity = TempAccountEntity(
            id = "tmio:${created.email}",
            address = created.email,
            password = PROVIDER_TEMPMAIL_IO,
            jwtToken = created.token,
            domain = created.email.substringAfter("@", domain),
            label = label.trim(),
            createdAt = now,
            expiresAt = expiresAt,
            isActive = true
        )
        accountDao.clearActiveFlags()
        accountDao.upsert(entity)
        return entity
    }

    private suspend fun createMeowMailAccount(
        domain: String,
        cleanCustom: String?,
        label: String,
        expiryHours: Int,
        usernamePrefix: String?
    ): TempAccountEntity {
        val meow = meowMailApi
            ?: throw IllegalStateException("Mail backend unavailable.")
        val requestedLocal = cleanCustom ?: generateReadableUsername(usernamePrefix)
        var resp = meow.createInbox(MeowInboxRequest(localPart = requestedLocal, domain = domain))
        if (!resp.isSuccessful && cleanCustom == null) {
            resp = meow.createInbox(MeowInboxRequest(domain = domain))
        }
        if (!resp.isSuccessful) {
            val hint = when (resp.code()) {
                400, 409, 422 -> "Address unavailable or invalid — try another username."
                429 -> "Rate limit reached — wait a few seconds and retry."
                else -> "Could not create inbox (HTTP ${resp.code()})."
            }
            throw IllegalStateException(hint)
        }

        val created = resp.body()?.data
            ?.takeIf { it.address.isNotBlank() }
            ?: throw IllegalStateException("Empty response from mail server.")

        val now = System.currentTimeMillis()
        val expiresAt = if (expiryHours > 0) now + expiryHours * 3_600_000L else null

        val entity = TempAccountEntity(
            id = "meow:${created.address}",
            address = created.address,
            password = PROVIDER_MEOWMAIL,
            jwtToken = PROVIDER_MEOWMAIL,
            domain = created.domain.ifBlank { domain },
            label = label.trim(),
            createdAt = now,
            expiresAt = expiresAt,
            isActive = true
        )
        accountDao.clearActiveFlags()
        accountDao.upsert(entity)
        return entity
    }

    private suspend fun createGuerrillaAccount(
        domain: String,
        cleanCustom: String?,
        label: String,
        expiryHours: Int,
        usernamePrefix: String?
    ): TempAccountEntity {
        val gm = guerrillaMailApi
            ?: throw IllegalStateException("Mail backend unavailable.")

        val initResp = gm.getEmailAddress(site = domain)
        if (!initResp.isSuccessful) {
            val hint = if (initResp.code() == 429) {
                "Rate limit reached — wait a few seconds and retry."
            } else {
                "Could not create inbox (HTTP ${initResp.code()})."
            }
            throw IllegalStateException(hint)
        }
        val initial = initResp.body()
            ?.takeIf { it.sidToken.isNotBlank() && it.emailAddr.isNotBlank() }
            ?: throw IllegalStateException("Empty response from mail server.")

        var sidToken = initial.sidToken
        var rawAddress = initial.emailAddr

        val targetUser = cleanCustom ?: generateReadableUsername(usernamePrefix).replace(".", "")
        val setResp = runCatching {
            gm.setEmailUser(emailUser = targetUser, sidToken = sidToken, site = domain)
        }.getOrNull()
        val updated = setResp?.takeIf { it.isSuccessful }?.body()
        if (updated != null && updated.emailAddr.isNotBlank()) {
            rawAddress = updated.emailAddr
            if (updated.sidToken.isNotBlank()) sidToken = updated.sidToken
        }

        // Guerrilla Mail delivers across all its domains in the same session; match the picked domain ending.
        val localPart = rawAddress.substringBefore("@")
        val resolvedAddress = "$localPart@$domain"
        val now = System.currentTimeMillis()
        val expiresAt = if (expiryHours > 0) now + expiryHours * 3_600_000L else null

        val entity = TempAccountEntity(
            id = "gm:$resolvedAddress",
            address = resolvedAddress,
            password = PROVIDER_GUERRILLA,
            jwtToken = sidToken,
            domain = domain,
            label = label.trim(),
            createdAt = now,
            expiresAt = expiresAt,
            isActive = true
        )
        accountDao.clearActiveFlags()
        accountDao.upsert(entity)
        return entity
    }

    suspend fun switchActiveAccount(accountId: String) {
        accountDao.setActiveAccount(accountId)
    }

    suspend fun updateAccountLabel(accountId: String, label: String) {
        accountDao.updateLabel(accountId, label.trim())
    }

    suspend fun updateAccountExpiry(accountId: String, expiryHours: Int) {
        val newExpiresAt = if (expiryHours <= 0) null else System.currentTimeMillis() + expiryHours * 3_600_000L
        accountDao.updateExpiry(accountId, newExpiresAt)
    }

    suspend fun setAccountSaved(accountId: String, saved: Boolean) {
        accountDao.setSaved(accountId, saved, if (saved) System.currentTimeMillis() else null)
    }

    suspend fun syncAccount(account: TempAccountEntity): SyncResult = withContext(Dispatchers.IO) {
        if (account.isMeowMail()) return@withContext syncMeowMailAccount(account)
        if (account.isTempMailIo()) return@withContext syncTempMailIoAccount(account)
        if (account.isGuerrilla()) return@withContext syncGuerrillaAccount(account)

        val activeApi = if (account.isMailGw()) (mailGwApi ?: api) else api

        try {
            var token = account.jwtToken
            var listResponse = activeApi.getMessages("Bearer $token")

            if (listResponse.code() == 401) {
                val refreshed = refreshToken(account) ?: return@withContext SyncResult.Error(
                    "Session expired. Create a new address or retry.",
                    isOffline = false
                )
                token = refreshed
                listResponse = activeApi.getMessages("Bearer $token")
            }

            if (!listResponse.isSuccessful) {
                val msg = if (listResponse.code() == 429) {
                    "Sync paused briefly (rate limit)."
                } else {
                    "Server returned ${listResponse.code()}"
                }
                return@withContext SyncResult.Error(msg, isOffline = false)
            }

            val remoteSummaries = listResponse.body()?.members
                ?.filterNot { it.isDeleted }
                .orEmpty()

            val existingIds = messageDao.getMessageIdsForAccount(account.id).toSet()
            val newlyArrived = mutableListOf<EmailMessageEntity>()
            val toUpsert = mutableListOf<EmailMessageEntity>()

            for (summary in remoteSummaries) {
                val isNew = summary.id !in existingIds
                val cached = if (!isNew) messageDao.getById(summary.id) else null

                if (cached != null && cached.isBodyCached) {
                    val updated = if (summary.seen && !cached.isRead) {
                        cached.copy(isRead = true)
                    } else {
                        cached
                    }
                    toUpsert.add(updated)
                } else {
                    val detailResp = runCatching {
                        activeApi.getMessageDetail("Bearer $token", summary.id)
                    }.getOrNull()
                    val detail = detailResp?.takeIf { it.isSuccessful }?.body()

                    val textBody = detail?.text.orEmpty().ifBlank { summary.intro }
                    val htmlBody = detail?.html?.joinToString("\n").orEmpty()
                    val otp = OtpExtractor.extract(summary.subject, textBody, summary.intro)
                    val trackers = HtmlSanitizer.countTrackers(htmlBody)

                    val entity = EmailMessageEntity(
                        id = summary.id,
                        accountId = account.id,
                        senderName = summary.from.name.ifBlank {
                            summary.from.address.substringBefore("@").ifBlank { "Unknown sender" }
                        },
                        senderAddress = summary.from.address,
                        subject = summary.subject.ifBlank { "(No subject)" },
                        intro = summary.intro,
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = otp,
                        receivedAt = TimeUtils.parseIsoToMillis(summary.createdAt),
                        isRead = cached?.isRead ?: summary.seen,
                        isBodyCached = detail != null,
                        trackersBlockedCount = trackers,
                        cachedAt = System.currentTimeMillis()
                    )
                    toUpsert.add(entity)
                    if (isNew && !summary.seen) {
                        newlyArrived.add(entity)
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                messageDao.upsertAll(toUpsert)
            }
            SyncResult.Success(newlyArrived)
        } catch (e: java.io.IOException) {
            SyncResult.Error("Offline — showing cached messages", isOffline = true)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Unable to refresh inbox", isOffline = false)
        }
    }

    private suspend fun syncTempMailIoAccount(account: TempAccountEntity): SyncResult {
        val tmIo = tempMailIoApi
            ?: return SyncResult.Error("Mail backend unavailable", isOffline = false)
        return try {
            val listResponse = tmIo.getMessages(account.address)
            if (!listResponse.isSuccessful) {
                if (listResponse.code() == 404) {
                    return SyncResult.Success(emptyList())
                }
                val msg = if (listResponse.code() == 429) {
                    "Sync paused briefly (rate limit)."
                } else {
                    "Server returned ${listResponse.code()}"
                }
                return SyncResult.Error(msg, isOffline = false)
            }

            val remoteMessages = listResponse.body().orEmpty()
            val existingIds = messageDao.getMessageIdsForAccount(account.id).toSet()
            val newlyArrived = mutableListOf<EmailMessageEntity>()
            val toUpsert = mutableListOf<EmailMessageEntity>()

            for (msg in remoteMessages) {
                val isNew = msg.id !in existingIds
                val cached = if (!isNew) messageDao.getById(msg.id) else null
                if (cached != null && cached.isBodyCached) {
                    toUpsert.add(cached)
                } else {
                    val htmlBody = msg.bodyHtml.orEmpty()
                    val textBody = msg.bodyText.orEmpty().ifBlank { stripHtmlToPreview(htmlBody, 2000) }
                    val subject = msg.subject.orEmpty().ifBlank { "(No subject)" }
                    val intro = textBody.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                        .take(140)
                    val (senderName, senderAddr) = parseSenderHeader(msg.from)
                    val otp = OtpExtractor.extract(subject, textBody, intro)
                    val trackers = HtmlSanitizer.countTrackers(htmlBody)

                    val entity = EmailMessageEntity(
                        id = msg.id,
                        accountId = account.id,
                        senderName = senderName,
                        senderAddress = senderAddr,
                        subject = subject,
                        intro = intro,
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = otp,
                        receivedAt = TimeUtils.parseIsoToMillis(msg.createdAt.orEmpty()),
                        isRead = cached?.isRead ?: false,
                        isBodyCached = true,
                        trackersBlockedCount = trackers,
                        cachedAt = System.currentTimeMillis()
                    )
                    toUpsert.add(entity)
                    if (isNew) {
                        newlyArrived.add(entity)
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                messageDao.upsertAll(toUpsert)
            }
            SyncResult.Success(newlyArrived)
        } catch (e: java.io.IOException) {
            SyncResult.Error("Offline — showing cached messages", isOffline = true)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Unable to refresh inbox", isOffline = false)
        }
    }

    private suspend fun syncMeowMailAccount(account: TempAccountEntity): SyncResult {
        val meow = meowMailApi
            ?: return SyncResult.Error("Mail backend unavailable", isOffline = false)
        return try {
            val listResponse = meow.getEmails(account.address)
            if (!listResponse.isSuccessful) {
                val msg = if (listResponse.code() == 429) {
                    "Sync paused briefly (rate limit)."
                } else {
                    "Server returned ${listResponse.code()}"
                }
                return SyncResult.Error(msg, isOffline = false)
            }

            val remoteSummaries = listResponse.body()?.data.orEmpty()
            val existingIds = messageDao.getMessageIdsForAccount(account.id).toSet()
            val newlyArrived = mutableListOf<EmailMessageEntity>()
            val toUpsert = mutableListOf<EmailMessageEntity>()

            for (summary in remoteSummaries) {
                val isNew = summary.id !in existingIds
                val cached = if (!isNew) messageDao.getById(summary.id) else null

                if (cached != null && cached.isBodyCached) {
                    toUpsert.add(cached)
                } else {
                    val detailResp = runCatching { meow.getEmailDetail(summary.id) }.getOrNull()
                    val detail = detailResp?.takeIf { it.isSuccessful }?.body()?.data

                    val htmlBody = detail?.htmlBody.orEmpty()
                    val textBody = detail?.textBody.orEmpty().ifBlank { stripHtmlToPreview(htmlBody, 2000) }
                    val subject = (detail?.subject ?: summary.subject).orEmpty().ifBlank { "(No subject)" }
                    val intro = textBody.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                        .take(140)
                    val (senderName, senderAddr) = parseSenderHeader(
                        rawSender = detail?.sender ?: summary.sender,
                        fallbackDomain = summary.mailedBy
                    )
                    val otp = OtpExtractor.extract(subject, textBody, intro)
                    val trackers = HtmlSanitizer.countTrackers(htmlBody)

                    val entity = EmailMessageEntity(
                        id = summary.id,
                        accountId = account.id,
                        senderName = senderName,
                        senderAddress = senderAddr,
                        subject = subject,
                        intro = intro,
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = otp,
                        receivedAt = TimeUtils.parseIsoToMillis(summary.receivedAt),
                        isRead = cached?.isRead ?: false,
                        isBodyCached = detail != null,
                        trackersBlockedCount = trackers,
                        cachedAt = System.currentTimeMillis()
                    )
                    toUpsert.add(entity)
                    if (isNew) {
                        newlyArrived.add(entity)
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                messageDao.upsertAll(toUpsert)
            }
            SyncResult.Success(newlyArrived)
        } catch (e: java.io.IOException) {
            SyncResult.Error("Offline — showing cached messages", isOffline = true)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Unable to refresh inbox", isOffline = false)
        }
    }

    private suspend fun syncGuerrillaAccount(account: TempAccountEntity): SyncResult {
        val gm = guerrillaMailApi
            ?: return SyncResult.Error("Mail backend unavailable", isOffline = false)
        return try {
            val checkResp = gm.checkEmail(seq = "0", sidToken = account.jwtToken)
            if (!checkResp.isSuccessful) {
                val msg = if (checkResp.code() == 429) {
                    "Sync paused briefly (rate limit)."
                } else {
                    "Server returned ${checkResp.code()}"
                }
                return SyncResult.Error(msg, isOffline = false)
            }

            val remoteSummaries = checkResp.body()?.list
                .orEmpty()
                .filter { it.mailId.isNotBlank() }

            val existingIds = messageDao.getMessageIdsForAccount(account.id).toSet()
            val newlyArrived = mutableListOf<EmailMessageEntity>()
            val toUpsert = mutableListOf<EmailMessageEntity>()

            for (summary in remoteSummaries) {
                val localId = "$PREFIX_GUERRILLA_MSG${summary.mailId}"
                val isNew = localId !in existingIds
                val cached = if (!isNew) messageDao.getById(localId) else null

                if (cached != null && cached.isBodyCached) {
                    toUpsert.add(cached)
                } else {
                    val detailResp = runCatching {
                        gm.fetchEmail(emailId = summary.mailId, sidToken = account.jwtToken)
                    }.getOrNull()
                    val detail = detailResp?.takeIf { it.isSuccessful }?.body()

                    val rawBody = detail?.mailBody.orEmpty()
                    val isHtml = rawBody.contains("<html", ignoreCase = true) ||
                        rawBody.contains("<body", ignoreCase = true) ||
                        rawBody.contains("<div", ignoreCase = true) ||
                        rawBody.contains("<p", ignoreCase = true) ||
                        rawBody.contains("<a ", ignoreCase = true)
                    val htmlBody = if (isHtml) rawBody else ""
                    val textBody = if (isHtml) {
                        stripHtmlToPreview(rawBody, 4000)
                    } else {
                        rawBody.ifBlank { summary.mailExcerpt }
                    }
                    val subject = (detail?.mailSubject ?: summary.mailSubject).ifBlank { "(No subject)" }
                    val intro = textBody.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                        .take(140)
                        .ifBlank { summary.mailExcerpt.take(140) }
                    val (senderName, senderAddr) = parseSenderHeader(detail?.mailFrom ?: summary.mailFrom)
                    val otp = OtpExtractor.extract(subject, textBody, intro)
                    val trackers = HtmlSanitizer.countTrackers(htmlBody)
                    val timestampMs = (detail?.mailTimestamp?.toLongOrNull()
                        ?: summary.mailTimestamp.toLongOrNull()
                        ?: 0L)
                        .let { if (it in 1L..9_999_999_999L) it * 1000L else it }
                        .takeIf { it > 0L }
                        ?: System.currentTimeMillis()

                    val entity = EmailMessageEntity(
                        id = localId,
                        accountId = account.id,
                        senderName = senderName,
                        senderAddress = senderAddr,
                        subject = subject,
                        intro = intro,
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = otp,
                        receivedAt = timestampMs,
                        isRead = cached?.isRead ?: (summary.mailRead == "1"),
                        isBodyCached = detail != null,
                        trackersBlockedCount = trackers,
                        cachedAt = System.currentTimeMillis()
                    )
                    toUpsert.add(entity)
                    if (isNew && summary.mailRead != "1") {
                        newlyArrived.add(entity)
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                messageDao.upsertAll(toUpsert)
            }
            SyncResult.Success(newlyArrived)
        } catch (e: java.io.IOException) {
            SyncResult.Error("Offline — showing cached messages", isOffline = true)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Unable to refresh inbox", isOffline = false)
        }
    }

    suspend fun ensureMessageBodyLoaded(messageId: String): EmailMessageEntity? =
        withContext(Dispatchers.IO) {
            val local = messageDao.getById(messageId) ?: return@withContext null
            if (local.isBodyCached) return@withContext local

            val account = accountDao.getById(local.accountId) ?: return@withContext local
            if (account.isTempMailIo()) {
                return@withContext local
            }
            if (account.isGuerrilla()) {
                val gm = guerrillaMailApi ?: return@withContext local
                return@withContext runCatching {
                    val rawId = messageId.removePrefix(PREFIX_GUERRILLA_MSG)
                    val detail = gm.fetchEmail(emailId = rawId, sidToken = account.jwtToken).body()
                        ?: return@runCatching local
                    val rawBody = detail.mailBody
                    val isHtml = rawBody.contains("<html", ignoreCase = true) ||
                        rawBody.contains("<div", ignoreCase = true) ||
                        rawBody.contains("<p", ignoreCase = true)
                    val htmlBody = if (isHtml) rawBody else ""
                    val textBody = if (isHtml) stripHtmlToPreview(rawBody, 4000) else rawBody.ifBlank { local.intro }
                    val updated = local.copy(
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = OtpExtractor.extract(local.subject, textBody, local.intro),
                        isBodyCached = true,
                        trackersBlockedCount = HtmlSanitizer.countTrackers(htmlBody),
                        cachedAt = System.currentTimeMillis()
                    )
                    messageDao.upsert(updated)
                    updated
                }.getOrDefault(local)
            }
            if (account.isMeowMail()) {
                val meow = meowMailApi ?: return@withContext local
                return@withContext runCatching {
                    val detail = meow.getEmailDetail(messageId).body()?.data ?: return@runCatching local
                    val htmlBody = detail.htmlBody.orEmpty()
                    val textBody = detail.textBody.orEmpty().ifBlank { stripHtmlToPreview(htmlBody, 2000) }
                    val updated = local.copy(
                        textBody = textBody,
                        htmlBody = htmlBody,
                        extractedOtp = OtpExtractor.extract(local.subject, textBody, local.intro),
                        isBodyCached = true,
                        trackersBlockedCount = HtmlSanitizer.countTrackers(htmlBody),
                        cachedAt = System.currentTimeMillis()
                    )
                    messageDao.upsert(updated)
                    updated
                }.getOrDefault(local)
            }

            val activeApi = if (account.isMailGw()) (mailGwApi ?: api) else api
            runCatching {
                var token = account.jwtToken
                var resp = activeApi.getMessageDetail("Bearer $token", messageId)
                if (resp.code() == 401) {
                    token = refreshToken(account) ?: return@runCatching local
                    resp = activeApi.getMessageDetail("Bearer $token", messageId)
                }
                val detail = resp.body() ?: return@runCatching local
                val textBody = detail.text.orEmpty().ifBlank { local.intro }
                val htmlBody = detail.html?.joinToString("\n").orEmpty()
                val updated = local.copy(
                    textBody = textBody,
                    htmlBody = htmlBody,
                    extractedOtp = OtpExtractor.extract(local.subject, textBody, local.intro),
                    isBodyCached = true,
                    trackersBlockedCount = HtmlSanitizer.countTrackers(htmlBody),
                    cachedAt = System.currentTimeMillis()
                )
                messageDao.upsert(updated)
                updated
            }.getOrDefault(local)
        }

    suspend fun markMessageRead(messageId: String) = withContext(Dispatchers.IO) {
        messageDao.markRead(messageId)
        val local = messageDao.getById(messageId) ?: return@withContext
        val account = accountDao.getById(local.accountId) ?: return@withContext
        if (!account.isMeowMail() && !account.isTempMailIo() && !account.isGuerrilla()) {
            val activeApi = if (account.isMailGw()) (mailGwApi ?: api) else api
            runCatching {
                activeApi.markMessageSeen("Bearer ${account.jwtToken}", messageId)
            }
        }
    }

    suspend fun deleteMessage(messageId: String) = withContext(Dispatchers.IO) {
        val local = messageDao.getById(messageId)
        messageDao.deleteById(messageId)
        if (local != null) {
            val account = accountDao.getById(local.accountId)
            if (account != null) {
                when {
                    account.isMeowMail() -> runCatching { meowMailApi?.deleteEmail(messageId) }
                    account.isTempMailIo() -> runCatching { tempMailIoApi?.deleteMessage(messageId) }
                    account.isGuerrilla() -> runCatching {
                        guerrillaMailApi?.deleteEmails(
                            emailId = messageId.removePrefix(PREFIX_GUERRILLA_MSG),
                            sidToken = account.jwtToken
                        )
                    }
                    account.isMailGw() -> runCatching { mailGwApi?.deleteMessage("Bearer ${account.jwtToken}", messageId) }
                    else -> runCatching { api.deleteMessage("Bearer ${account.jwtToken}", messageId) }
                }
            }
        }
    }

    suspend fun deleteAccount(accountId: String) = withContext(Dispatchers.IO) {
        val account = accountDao.getById(accountId)
        if (account != null) {
            when {
                account.isMeowMail() -> runCatching { meowMailApi?.purgeInbox(account.address) }
                account.isTempMailIo() -> runCatching {
                    tempMailIoApi?.deleteInbox(
                        account.address,
                        TempMailIoDeleteInboxRequest(account.jwtToken)
                    )
                }
                account.isGuerrilla() -> Unit
                account.isMailGw() -> runCatching {
                    mailGwApi?.deleteAccount("Bearer ${account.jwtToken}", accountId.removePrefix(PREFIX_MAIL_GW))
                }
                else -> runCatching { api.deleteAccount("Bearer ${account.jwtToken}", accountId) }
            }
        }
        val wasActive = account?.isActive == true
        messageDao.deleteForAccount(accountId)
        accountDao.deleteById(accountId)
        if (wasActive) {
            val remaining = accountDao.getAll()
            if (remaining.isNotEmpty()) {
                accountDao.setActiveAccount(remaining.first().id)
            }
        }
    }

    suspend fun saveGmailAlias(
        baseGmail: String,
        aliasAddress: String,
        aliasType: String,
        siteTag: String,
        notes: String = ""
    ) {
        aliasDao.upsert(
            GmailAliasEntity(
                baseGmail = baseGmail.trim().lowercase(),
                aliasAddress = aliasAddress.trim().lowercase(),
                aliasType = aliasType,
                siteTag = siteTag.trim(),
                notes = notes.trim()
            )
        )
    }

    suspend fun toggleAliasFavorite(id: Long, favorite: Boolean) {
        aliasDao.updateFavorite(id, favorite)
    }

    suspend fun updateAliasDetails(id: Long, siteTag: String, notes: String) {
        aliasDao.updateDetails(id, siteTag.trim(), notes.trim())
    }

    suspend fun deleteAlias(id: Long) {
        aliasDao.deleteById(id)
    }

    suspend fun clearMessageCache() {
        messageDao.deleteAll()
    }

    suspend fun wipeAllData() = withContext(Dispatchers.IO) {
        val accounts = accountDao.getAll()
        accounts.forEach { acc ->
            when {
                acc.isMeowMail() -> runCatching { meowMailApi?.purgeInbox(acc.address) }
                acc.isTempMailIo() -> runCatching {
                    tempMailIoApi?.deleteInbox(acc.address, TempMailIoDeleteInboxRequest(acc.jwtToken))
                }
                acc.isGuerrilla() -> Unit
                acc.isMailGw() -> runCatching {
                    mailGwApi?.deleteAccount("Bearer ${acc.jwtToken}", acc.id.removePrefix(PREFIX_MAIL_GW))
                }
                else -> runCatching { api.deleteAccount("Bearer ${acc.jwtToken}", acc.id) }
            }
        }
        messageDao.deleteAll()
        accountDao.deleteAll()
        aliasDao.deleteAll()
    }

    private suspend fun refreshToken(account: TempAccountEntity): String? {
        if (account.isMeowMail() || account.isTempMailIo() || account.isGuerrilla()) return null
        val activeApi = if (account.isMailGw()) (mailGwApi ?: api) else api
        return runCatching {
            val resp = activeApi.getToken(CredentialsRequest(account.address, account.password))
            if (resp.isSuccessful) {
                val token = resp.body()?.token
                if (!token.isNullOrBlank()) {
                    accountDao.updateToken(account.id, token)
                    return@runCatching token
                }
            }
            null
        }.getOrNull()
    }

    private fun generateReadableUsername(forcedPrefix: String? = null): String {
        val prefixes = listOf(
            "swift", "clear", "frost", "quiet", "slate", "cedar", "cloud",
            "drift", "spark", "linen", "prism", "amber", "nova", "pulse", "crisp"
        )
        val nouns = listOf(
            "drop", "box", "mail", "leaf", "wave", "pine", "mint", "note",
            "desk", "vault", "glass", "lane", "port", "peak", "line"
        )
        val cleanForced = forcedPrefix
            ?.trim()
            ?.lowercase()
            ?.replace(Regex("""[^a-z0-9]"""), "")
            ?.takeIf { it.length in 2..8 }
        val prefix = cleanForced ?: prefixes[secureRandom.nextInt(prefixes.size)]
        val noun = nouns[secureRandom.nextInt(nouns.size)]
        val digits = 100 + abs(secureRandom.nextInt(900))
        return "$prefix.$noun$digits"
    }

    private fun generateStrongPassword(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#_"
        return buildString(20) {
            repeat(20) { append(chars[secureRandom.nextInt(chars.length)]) }
        }
    }

    companion object {
        const val PROVIDER_MEOWMAIL = "__meowmail__"
        const val PROVIDER_TEMPMAIL_IO = "__tempmailio__"
        const val PROVIDER_GUERRILLA = "__guerrilla__"
        const val PREFIX_MAIL_GW = "mailgw:"
        const val PREFIX_GUERRILLA_MSG = "gmmsg:"
        val GUERRILLA_DOMAINS = listOf(
            "sharklasers.com",
            "grr.la",
            "guerrillamailblock.com",
            "guerrillamail.com"
        )

        fun parseSenderHeader(
            rawSender: String?,
            fallbackDomain: String? = null
        ): Pair<String, String> {
            val raw = rawSender.orEmpty().trim()
            if (raw.isBlank()) {
                val addr = fallbackDomain?.takeIf { it.isNotBlank() } ?: ""
                val name = addr.ifBlank { "Unknown sender" }
                return name to addr
            }
            val angleMatch = Regex("""^(.*?)<([^<>]+@[^<>]+)>$""").find(raw)
            if (angleMatch != null) {
                val displayName = angleMatch.groupValues[1].trim().trim('"', '\'')
                val email = angleMatch.groupValues[2].trim()
                val safeName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Unknown sender" } }
                return safeName to email
            }
            val cleanEmail = raw.trim('<', '>')
            val derivedName = if ('@' in cleanEmail) {
                cleanEmail.substringBefore("@").ifBlank { "Unknown sender" }
            } else {
                cleanEmail
            }
            return derivedName to cleanEmail
        }

        private fun stripHtmlToPreview(html: String, maxLen: Int): String {
            if (html.isBlank()) return ""
            return html
                .replace(Regex("""(?is)<style[^>]*>.*?</style>"""), " ")
                .replace(Regex("""(?is)<script[^>]*>.*?</script>"""), " ")
                .replace(Regex("""<[^>]+>"""), " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .take(maxLen)
        }
    }
}
