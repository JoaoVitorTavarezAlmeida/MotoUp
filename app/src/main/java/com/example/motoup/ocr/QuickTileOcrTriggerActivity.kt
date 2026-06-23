package com.example.motoup.ocr

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity

class QuickTileOcrTriggerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("MotoUpOCR", "QuickTileOcrTriggerActivity aberta")
        val appContext = applicationContext
        Handler(Looper.getMainLooper()).postDelayed({
            Log.d("MotoUpOCR", "Executando captura do Quick Tile")
            OcrCaptureCoordinator.triggerFromQuickTile(appContext)
        }, CAPTURE_AFTER_COLLAPSE_DELAY_MS)
        Log.d("MotoUpOCR", "Captura agendada apos recolher shade")
        finish()
        Log.d("MotoUpOCR", "QuickTileOcrTriggerActivity finalizada")
    }

    companion object {
        private const val CAPTURE_AFTER_COLLAPSE_DELAY_MS = 800L
    }
}
