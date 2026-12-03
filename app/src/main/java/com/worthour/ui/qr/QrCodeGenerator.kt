package com.worthour.ui.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QrCodeGenerator {

    /**
     * Encodes [content] string into a QR Code [Bitmap] with explicit UTF-8 encoding.
     * [sizePx] specifies the width and height of the resulting bitmap in pixels.
     * [quietZoneMargin] specifies the white margin around the QR code matrix (default 2 blocks).
     */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        quietZoneMargin: Int = 2
    ): Bitmap? {
        if (content.isBlank()) return null

        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to quietZoneMargin
            )

            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )

            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Returns the size of [content] when encoded as UTF-8 bytes.
     */
    fun getUtf8ByteSize(content: String): Int {
        return content.toByteArray(Charsets.UTF_8).size
    }
}
