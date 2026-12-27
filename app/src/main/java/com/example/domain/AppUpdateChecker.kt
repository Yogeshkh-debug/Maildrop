package com.example.domain

import com.example.BuildConfig
import com.example.data.remote.GitHubReleaseApi
import com.example.data.remote.GitHubReleaseDto
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class AppUpdateInfo(
    val updateKey: String,
    val versionLabel: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?
)

class AppUpdateRepository(
    private val gitHubReleaseApi: GitHubReleaseApi
) {
    suspend fun checkForUpdate(): Result<AppUpdateInfo?> = runCatching {
        val response = gitHubReleaseApi.getLatestRelease()
        if (!response.isSuccessful) {
            error("Update check failed (${response.code()})")
        }
        val dto = response.body() ?: return@runCatching null
        AppUpdateEvaluator.evaluate(
            release = dto,
            currentVersion = BuildConfig.VERSION_NAME,
            currentCommitSha = BuildConfig.BUILD_COMMIT_SHA,
            buildEpochSec = BuildConfig.BUILD_EPOCH_SEC,
            currentBuildNumber = BuildConfig.CI_BUILD_NUMBER
        )
    }
}

object AppUpdateEvaluator {
    private const val REPO_RELEASE_PREFIX = "https://github.com/Yogeshkh-debug/Maildrop/"
    private const val DEFAULT_RELEASES_URL = "https://github.com/Yogeshkh-debug/Maildrop/releases/latest"
    private val BUILD_NUM_REGEX = Regex("""build\s*#(\d+)""", RegexOption.IGNORE_CASE)

    fun evaluate(
        release: GitHubReleaseDto,
        currentVersion: String,
        currentCommitSha: String,
        buildEpochSec: Long,
        currentBuildNumber: Int = 0
    ): AppUpdateInfo? {
        if (release.draft || release.prerelease) return null

        val remoteVersion = release.tagName.trim().removePrefix("v").removePrefix("V")
        if (remoteVersion.isBlank()) return null

        val versionCmp = compareVersions(remoteVersion, currentVersion)
        val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        val assetEpoch = parseIsoUtcEpochSeconds(apkAsset?.updatedAt ?: release.publishedAt)
        val remoteBuildNumber = BUILD_NUM_REGEX.find(release.body)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val isSameVersionNewerBuildNum = versionCmp == 0 &&
            currentBuildNumber > 0 &&
            remoteBuildNumber != null &&
            remoteBuildNumber > currentBuildNumber

        val isSameVersionNewerCommit = versionCmp == 0 &&
            buildEpochSec > 0L &&
            currentCommitSha.isNotBlank() &&
            release.targetCommitish.isNotBlank() &&
            !release.targetCommitish.startsWith(currentCommitSha, ignoreCase = true) &&
            assetEpoch > buildEpochSec + 10L

        val isSameVersionNewerBuild = isSameVersionNewerBuildNum || isSameVersionNewerCommit

        if (versionCmp <= 0 && !isSameVersionNewerBuild) {
            return null
        }

        val safeReleaseUrl = release.htmlUrl.trim()
            .takeIf { it.startsWith(REPO_RELEASE_PREFIX, ignoreCase = true) }
            ?: DEFAULT_RELEASES_URL

        val safeApkUrl = apkAsset?.browserDownloadUrl?.trim()
            ?.takeIf {
                it.startsWith(REPO_RELEASE_PREFIX, ignoreCase = true) ||
                    it.startsWith("https://objects.githubusercontent.com/", ignoreCase = true)
            }

        val shortSha = release.targetCommitish.trim().take(7)
        val updateKey = when {
            remoteBuildNumber != null -> "v$remoteVersion#$remoteBuildNumber"
            versionCmp > 0 -> "v$remoteVersion"
            else -> "v$remoteVersion@${shortSha.ifBlank { assetEpoch.toString() }}"
        }

        val cleanNotes = release.body.trim().ifBlank {
            "A new Maildrop update is available on GitHub Releases with the latest improvements and fixes."
        }

        val label = when {
            versionCmp > 0 -> "v$remoteVersion"
            remoteBuildNumber != null -> "v$remoteVersion • #$remoteBuildNumber"
            else -> "v$remoteVersion • New Build"
        }

        return AppUpdateInfo(
            updateKey = updateKey,
            versionLabel = label,
            releaseNotes = cleanNotes,
            releaseUrl = safeReleaseUrl,
            apkDownloadUrl = safeApkUrl
        )
    }

    fun compareVersions(remote: String, current: String): Int {
        val rParts = remote.split('.', '-', '_').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split('.', '-', '_').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun parseIsoUtcEpochSeconds(iso: String): Long {
        val trimmed = iso.trim()
        if (trimmed.isBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            (fmt.parse(trimmed)?.time ?: 0L) / 1000L
        }.getOrDefault(0L)
    }
}
