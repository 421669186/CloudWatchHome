package com.cloudwatchhome.pairing

import android.app.Activity
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

/**
 * ZXing 嵌入式扫码 ActivityResultContract
 *
 * 观看端使用方式:
 * ```
 * private val scanLauncher = registerForActivityResult(QRScannerContract()) { result ->
 *     val pairing = QRPairingManager().parsePairingData(result ?: return@registerForActivityResult)
 *     pairing?.let { (deviceId, secret) ->
 *         // 发起配对请求
 *     }
 * }
 * scanLauncher.launch(null)
 * ```
 */
class QRScannerContract : ActivityResultContract<Unit?, String?>() {

    override fun createIntent(context: android.content.Context, input: Unit?): Intent {
        return Intent(context, com.journeyapps.barcodescanner.CaptureActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): String? {
        if (resultCode != Activity.RESULT_OK || intent == null) return null
        return intent.getStringExtra("SCAN_RESULT")
            ?: intent.getStringExtra(com.journeyapps.barcodescanner.CaptureActivity.EXTRA_RESULT)
    }
}
