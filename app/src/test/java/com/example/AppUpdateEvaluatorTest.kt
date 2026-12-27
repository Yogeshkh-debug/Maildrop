package com.example

import com.example.data.remote.GitHubAssetDto
import com.example.data.remote.GitHubReleaseDto
import com.example.domain.AppUpdateEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateEvaluatorTest {

    @Test
    fun higherSemVer_returnsUpdate() {
        val release = GitHubReleaseDto(
            tagName = "v1.1",
            body = "Faster inbox sync and UI polish",
            htmlUrl = "https://github.com/Yogeshkh-debug/Maildrop/releases/tag/v1.1",
            targetCommitish = "deadbeef",
            assets = listOf(
                GitHubAssetDto(
                    name = "Maildrop-v1.1.apk",
                    browserDownloadUrl = "https://github.com/Yogeshkh-debug/Maildrop/releases/download/v1.1/Maildrop-v1.1.apk",
                    updatedAt = "2026-12-27T18:00:00Z"
                )
            )
        )
        val result = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.0",
            currentCommitSha = "abc1234",
            buildEpochSec = 1_798_390_000L
        )
        assertNotNull(result)
        assertEquals("v1.1", result?.updateKey)
        assertEquals("v1.1", result?.versionLabel)
    }

    @Test
    fun semVerNumericComparison_handlesDoubleDigits() {
        assertTrue(AppUpdateEvaluator.compareVersions("1.10.0", "1.2.0") > 0)
        assertEquals(0, AppUpdateEvaluator.compareVersions("1.0", "1.0.0"))
    }

    @Test
    fun sameVersionSameCommit_returnsNull() {
        val release = GitHubReleaseDto(
            tagName = "v1.0",
            htmlUrl = "https://github.com/Yogeshkh-debug/Maildrop/releases/tag/v1.0",
            targetCommitish = "abc1234567890",
            publishedAt = "2026-12-27T17:45:00Z",
            assets = listOf(
                GitHubAssetDto(
                    name = "Maildrop-v1.0.apk",
                    updatedAt = "2026-12-27T17:46:00Z"
                )
            )
        )
        val result = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.0",
            currentCommitSha = "abc1234",
            buildEpochSec = 1_798_390_000L
        )
        assertNull(result)
    }

    @Test
    fun sameVersionNewerCiBuild_returnsUpdate() {
        val release = GitHubReleaseDto(
            tagName = "v1.0",
            htmlUrl = "https://github.com/Yogeshkh-debug/Maildrop/releases/tag/v1.0",
            targetCommitish = "fedcba987654",
            assets = listOf(
                GitHubAssetDto(
                    name = "Maildrop-v1.0.apk",
                    updatedAt = "2026-12-28T00:00:00Z"
                )
            )
        )
        val result = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.0",
            currentCommitSha = "abc1234",
            buildEpochSec = 1_700_000_000L
        )
        assertNotNull(result)
        assertEquals("v1.0@fedcba9", result?.updateKey)
    }

    @Test
    fun untrustedReleaseUrl_fallsBackToOfficialRepoReleases() {
        val release = GitHubReleaseDto(
            tagName = "v2.0",
            htmlUrl = "https://evil.example.com/phish.apk",
            assets = emptyList()
        )
        val result = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.0",
            currentCommitSha = "",
            buildEpochSec = 0L
        )
        assertNotNull(result)
        assertEquals(
            "https://github.com/Yogeshkh-debug/Maildrop/releases/latest",
            result?.releaseUrl
        )
    }

    @Test
    fun sameVersionHigherCiBuildNumber_returnsUpdate() {
        val release = GitHubReleaseDto(
            tagName = "v1.1",
            body = "Automated Android APK build for Maildrop v1.1 (build #18 • deadbee).",
            htmlUrl = "https://github.com/Yogeshkh-debug/Maildrop/releases/tag/v1.1",
            targetCommitish = "deadbee123456"
        )
        val newer = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.1",
            currentCommitSha = "abc1234",
            buildEpochSec = 0L,
            currentBuildNumber = 17
        )
        assertNotNull(newer)
        assertEquals("v1.1#18", newer?.updateKey)

        val same = AppUpdateEvaluator.evaluate(
            release = release,
            currentVersion = "1.1",
            currentCommitSha = "deadbee",
            buildEpochSec = 0L,
            currentBuildNumber = 18
        )
        assertNull(same)
    }
}
