package com.xiaoxlh.holerord

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.xiaoxlh.holerord.ui.components.QrCodeEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeEncoderTest {

    @Test
    fun encodesAndRoundTripDecodesMicrosoftDeviceUrl() {
        val url = "https://microsoft.com/devicelogin"
        val matrix = QrCodeEncoder.encode(url)
        assertNotNull(matrix)
        matrix!!
        assertTrue(matrix.size >= 21)

        // Render QR matrix with a 4-module quiet zone and decode back using ZXing QRCodeReader
        val scale = 4
        val quiet = 4
        val side = (matrix.size + quiet * 2) * scale
        val pixels = IntArray(side * side) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix[x, y]) {
                    val baseY = (y + quiet) * scale
                    val baseX = (x + quiet) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (baseY + dy) * side
                        for (dx in 0 until scale) {
                            pixels[rowOffset + baseX + dx] = 0xFF000000.toInt()
                        }
                    }
                }
            }
        }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))
        val decoded = QRCodeReader().decode(bitmap)
        assertEquals(url, decoded.text)
    }

    @Test
    fun returnsNullForBlankContent() {
        assertNull(QrCodeEncoder.encode("   "))
    }
}
