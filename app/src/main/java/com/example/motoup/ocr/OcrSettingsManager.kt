package com.example.motoup.ocr

import android.content.Context
import android.util.Log

class OcrSettingsManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isManualOcrEnabled(): Boolean = prefs.getBoolean(KEY_MANUAL_OCR_ENABLED, true)
    fun setManualOcrEnabled(enabled: Boolean) = putBoolean(KEY_MANUAL_OCR_ENABLED, enabled, "Configuracao OCR manual")

    fun isAutoTriggerOcrEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TRIGGER_OCR_ENABLED, false)
    fun setAutoTriggerOcrEnabled(enabled: Boolean) = putBoolean(KEY_AUTO_TRIGGER_OCR_ENABLED, enabled, "Configuracao OCR por gatilho")

    fun isQuickTileOcrEnabled(): Boolean = prefs.getBoolean(KEY_QUICK_TILE_OCR_ENABLED, false)
    fun setQuickTileOcrEnabled(enabled: Boolean) = putBoolean(KEY_QUICK_TILE_OCR_ENABLED, enabled, "Configuracao Quick Tile")

    fun shouldKeepCaptureSessionActive(): Boolean = prefs.getBoolean(KEY_KEEP_CAPTURE_SESSION_ACTIVE, false)
    fun setKeepCaptureSessionActive(enabled: Boolean) = putBoolean(KEY_KEEP_CAPTURE_SESSION_ACTIVE, enabled, "Configuracao manter sessao")

    fun getOcrAreaConfig(): OcrAreaConfig = OcrAreaConfig.load(prefsContext)
    fun setOcrAreaConfig(config: OcrAreaConfig) = OcrAreaConfig.save(prefsContext, config)

    private val prefsContext = context.applicationContext

    private fun putBoolean(key: String, enabled: Boolean, label: String) {
        Log.d("MotoUpOCR", "$label ativada/desativada: $enabled")
        prefs.edit().putBoolean(key, enabled).apply()
    }

    companion object {
        const val PREFS_NAME = "motoup_preferences"
        const val KEY_MANUAL_OCR_ENABLED = "ocr_manual_enabled"
        const val KEY_AUTO_TRIGGER_OCR_ENABLED = "ocr_auto_trigger_enabled"
        const val KEY_QUICK_TILE_OCR_ENABLED = "ocr_quick_tile_enabled"
        const val KEY_KEEP_CAPTURE_SESSION_ACTIVE = "ocr_keep_capture_session_active"
    }
}
