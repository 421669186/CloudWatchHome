package com.cloudwatchhome.pairing

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/**
 * 二维码配对管理器 — 共享模块
 *
 * 采集端：生成二维码（deviceId + secret）
 * 观看端：扫描二维码 + 解析配对数据
 */
class QRPairingManager {

    companion object {
        private const val QR_WIDTH = 512
        private const val QR_HEIGHT = 512
        private const val PAIRING_DATA_SEPARATOR = "::"
    }

    /**
     * 构造二维码内容字符串
     */
    fun buildPairingContent(deviceId: String, secret: String): String {
        return "$deviceId$PAIRING_DATA_SEPARATOR$secret"
    }

    /**
     * 解析扫描到的二维码内容
     * @return Pair(deviceId, secret) 或 null（格式不匹配）
     */
    fun parsePairingData(qrContent: String): Pair<String, String>? {
        val parts = qrContent.split(PAIRING_DATA_SEPARATOR)
        return if (parts.size == 2) {
            Pair(parts[0], parts[1])
        } else {
            null
        }
    }

    /**
     * 生成二维码 Bitmap
     * 使用 ZXing QRCodeWriter
     */
    fun generateQRBitmap(deviceId: String, secret: String): Bitmap? {
        return try {
            val content = buildPairingContent(deviceId, secret)
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, QR_WIDTH, QR_HEIGHT)

            val bitmap = Bitmap.createBitmap(QR_WIDTH, QR_HEIGHT, Bitmap.Config.RGB_565)
            for (x in 0 until QR_WIDTH) {
                for (y in 0 until QR_HEIGHT) {
                    bitmap.setPixel(
                        x, y,
                        if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                    )
                }
            }
            bitmap
        } catch (e: Exception) {
            null
        }
    }
}
