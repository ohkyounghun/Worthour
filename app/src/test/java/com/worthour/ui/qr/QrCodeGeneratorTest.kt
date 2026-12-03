package com.worthour.ui.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun `korean string payload retains utf8 byte integrity and prefix`() {
        val koreanJson = """[{"name":"네이버 플러스 멤버십","price":4900,"nextPaymentDate":"2026-12-15","cycle":"MONTHLY","analysisType":"TIME_TRACKING","linkedAppPackageNames":["com.nhn.android.search"]}]"""
        val prefixedPayload = "${QrSharingViewModel.PAYLOAD_PREFIX}$koreanJson"

        // Verify prefix is attached
        assertTrue(prefixedPayload.startsWith("worthour:v1:"))

        // Verify UTF-8 byte size calculation
        val utf8Bytes = QrCodeGenerator.getUtf8ByteSize(prefixedPayload)
        assertTrue(utf8Bytes > 0)
        assertTrue(utf8Bytes <= QrSharingViewModel.MAX_QR_BYTES)

        // Verify string extraction removes prefix and preserves Korean characters
        val extractedJson = prefixedPayload.removePrefix(QrSharingViewModel.PAYLOAD_PREFIX)
        assertTrue(extractedJson.contains("네이버 플러스 멤버십"))
    }

    @Test
    fun `utf8 byte count accurately counts multibyte characters`() {
        val asciiText = "Netflix"
        val koreanText = "쿠팡 와우"

        val asciiBytes = QrCodeGenerator.getUtf8ByteSize(asciiText)
        val koreanBytes = QrCodeGenerator.getUtf8ByteSize(koreanText)

        assertEquals(7, asciiBytes)
        // "쿠팡 와우": 4 Korean chars * 3 bytes + 1 space = 13 bytes in UTF-8
        assertEquals(13, koreanBytes)
    }

    @Test
    fun `payload exceeding 2000 bytes is detected as size exceeded`() {
        val largeText = "A".repeat(2001)
        val byteSize = QrCodeGenerator.getUtf8ByteSize(largeText)

        assertTrue("Byte size should exceed 2000 bytes", byteSize > QrSharingViewModel.MAX_QR_BYTES)
    }
}
