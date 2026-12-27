package com.example

import com.example.domain.GmailAliasGenerator
import com.example.domain.HtmlSanitizer
import com.example.domain.OtpExtractor
import com.example.domain.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaildropDomainTest {

    @Test
    fun otpExtractor_detectsVerificationCode() {
        assertEquals("482910", OtpExtractor.extract("Your verification code", "Use 482910 to sign in."))
        assertEquals("7314", OtpExtractor.extract("Login PIN", "Your one-time code is 7314"))
        assertNull(OtpExtractor.extract("Weekly Digest", "Welcome to our 2026 recap newsletter!"))
    }

    @Test
    fun gmailAliasGenerator_validatesAndBuildsAliases() {
        assertTrue(GmailAliasGenerator.isValidGmail("alex.smith@gmail.com"))
        assertFalse(GmailAliasGenerator.isValidGmail("alex@yahoo.com"))
        assertEquals("alexsmith+news@gmail.com", GmailAliasGenerator.generatePlusAlias("alex.smith@gmail.com", "News!"))
        val dot = GmailAliasGenerator.generateDotAlias("alexsmith@gmail.com", seedOffset = 3)
        assertTrue(dot.endsWith("@gmail.com"))
        assertTrue(dot.contains("."))
    }

    @Test
    fun htmlSanitizer_blocksScriptsAndTrackingPixels() {
        val raw = """<div>Hello<script>alert(1)</script><img width="1" height="1" src="https://track.example/pixel.gif"><img src="https://cdn.example/banner.png"></div>"""
        val blockedResult = HtmlSanitizer.sanitize(raw, blockRemoteImages = true, isDarkMode = false)
        assertFalse(blockedResult.htmlDocument.contains("<script>"))
        assertFalse(blockedResult.htmlDocument.contains("pixel.gif"))
        assertFalse(blockedResult.htmlDocument.contains("banner.png"))
        assertTrue(blockedResult.htmlDocument.contains("Content-Security-Policy"))
        assertTrue(blockedResult.blockedItemsCount >= 3)

        val allowedImagesResult = HtmlSanitizer.sanitize(raw, blockRemoteImages = false, isDarkMode = false)
        assertFalse(allowedImagesResult.htmlDocument.contains("<script>"))
        assertFalse(allowedImagesResult.htmlDocument.contains("pixel.gif"))
        assertTrue(allowedImagesResult.htmlDocument.contains("banner.png"))
    }

    @Test
    fun qrCodeGenerator_buildsMatrix() {
        val matrix = QrCodeGenerator.generate("swift.drop123@example.com")
        assertNotNull(matrix)
        assertTrue(matrix!!.size > 0)
    }

    @Test
    fun parseSenderHeader_extractsNameAndAddress() {
        val (name1, addr1) = com.example.data.MailRepository.parseSenderHeader("GitHub <noreply@github.com>")
        assertEquals("GitHub", name1)
        assertEquals("noreply@github.com", addr1)

        val (name2, addr2) = com.example.data.MailRepository.parseSenderHeader("alerts@service.io")
        assertEquals("alerts", name2)
        assertEquals("alerts@service.io", addr2)
    }

    @Test
    fun timeUtils_parsesIsoWithMicroseconds() {
        val millis = com.example.domain.TimeUtils.parseIsoToMillis("2026-12-27T13:52:04.123456Z")
        assertTrue(millis > 1_700_000_000_000L)
    }
}
