package com.example.motoup.ocr

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity

class OcrCaptureActivity : ComponentActivity() {
    private lateinit var captureManager: ScreenCaptureManager
    private var source: OcrTriggerSource = OcrTriggerSource.MANUAL_MODO_RUA
    private var packageNameForTrigger: String? = null

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        Log.d("MotoUpOCR", "Resultado MediaProjection: resultCode=${result.resultCode}, data=${result.data != null}")
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            capture(result.resultCode, result.data!!)
        } else {
            Log.d("MotoUpOCR", "Permissao negada ou data nulo")
            ScreenCaptureService.sessionState = ScreenCaptureSessionState.Inactive
            sendResult(success = false, rawText = "", error = "Permissao de captura cancelada")
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        source = intent.getStringExtra(EXTRA_SOURCE)
            ?.let { runCatching { OcrTriggerSource.valueOf(it) }.getOrNull() }
            ?: OcrTriggerSource.MANUAL_MODO_RUA
        packageNameForTrigger = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        captureManager = ScreenCaptureManager(this)
        Log.d("MotoUpOCR", "Solicitando permissao MediaProjection")
        ScreenCaptureService.sessionState = ScreenCaptureSessionState.RequestingPermission
        projectionLauncher.launch(captureManager.permissionIntent())
    }

    private fun capture(resultCode: Int, data: Intent) {
        Log.d("MotoUpOCR", "Permissao aceita")
        ScreenCaptureService.startSessionAndCapture(this, resultCode, data, source, packageNameForTrigger, null)
        finish()
    }

    private fun sendResult(success: Boolean, rawText: String, error: String?) {
        sendBroadcast(
            Intent(ACTION_OCR_RESULT)
                .setPackage(packageName)
                .putExtra(EXTRA_SUCCESS, success)
                .putExtra(EXTRA_RAW_TEXT, rawText)
                .putExtra(EXTRA_ERROR, error),
        )
    }

    companion object {
        const val ACTION_OCR_RESULT = "com.example.motoup.OCR_RESULT"
        const val EXTRA_SUCCESS = "success"
        const val EXTRA_RAW_TEXT = "raw_text"
        const val EXTRA_ERROR = "error"
        const val EXTRA_SOURCE = "source"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_VALUE_CENTS = "value_cents"
    }
}
