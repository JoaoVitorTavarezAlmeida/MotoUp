package com.example.motoup.ocr

import android.content.Context
import android.util.Log

class PendingOcrSuggestionRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setPendingSuggestion(suggestion: PendingOcrRideSuggestion) {
        prefs.edit()
            .putLong(KEY_ID, suggestion.id)
            .putString(KEY_SOURCE, suggestion.source.name)
            .putString(KEY_PACKAGE, suggestion.packageName)
            .putString(KEY_APP_NAME, suggestion.appName)
            .putLong(KEY_VALUE_CENTS, suggestion.detectedValueInCents)
            .putString(KEY_FORMATTED_VALUE, suggestion.formattedValue)
            .putString(KEY_RAW_TEXT, suggestion.rawOcrText)
            .putLong(KEY_DETECTED_AT, suggestion.detectedAt)
            .apply()
        Log.d("MotoUpOCR", "Sugestao pendente criada: ${suggestion.formattedValue}")
    }

    fun getPendingSuggestion(): PendingOcrRideSuggestion? {
        val value = prefs.getLong(KEY_VALUE_CENTS, 0L)
        if (value <= 0L) return null
        val source = prefs.getString(KEY_SOURCE, null)
            ?.let { runCatching { OcrTriggerSource.valueOf(it) }.getOrNull() }
            ?: OcrTriggerSource.MANUAL_MODO_RUA
        return PendingOcrRideSuggestion(
            id = prefs.getLong(KEY_ID, 0L),
            source = source,
            packageName = prefs.getString(KEY_PACKAGE, null),
            appName = prefs.getString(KEY_APP_NAME, null),
            detectedValueInCents = value,
            formattedValue = prefs.getString(KEY_FORMATTED_VALUE, null).orEmpty(),
            rawOcrText = prefs.getString(KEY_RAW_TEXT, null).orEmpty(),
            detectedAt = prefs.getLong(KEY_DETECTED_AT, 0L),
        )
    }

    fun clearPendingSuggestion() {
        prefs.edit()
            .remove(KEY_ID)
            .remove(KEY_SOURCE)
            .remove(KEY_PACKAGE)
            .remove(KEY_APP_NAME)
            .remove(KEY_VALUE_CENTS)
            .remove(KEY_FORMATTED_VALUE)
            .remove(KEY_RAW_TEXT)
            .remove(KEY_DETECTED_AT)
            .apply()
        Log.d("MotoUpOCR", "Sugestao ignorada")
    }

    fun observePendingSuggestion(onChange: (PendingOcrRideSuggestion?) -> Unit): AutoCloseable {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key in observedKeys) onChange(getPendingSuggestion())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return AutoCloseable { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private const val PREFS_NAME = "motoup_preferences"
        private const val KEY_ID = "pending_ocr_id"
        private const val KEY_SOURCE = "pending_ocr_source"
        private const val KEY_PACKAGE = "pending_ocr_package"
        private const val KEY_APP_NAME = "pending_ocr_app_name"
        private const val KEY_VALUE_CENTS = "pending_ocr_value_cents"
        private const val KEY_FORMATTED_VALUE = "pending_ocr_formatted_value"
        private const val KEY_RAW_TEXT = "pending_ocr_raw_text"
        private const val KEY_DETECTED_AT = "pending_ocr_detected_at"
        private val observedKeys = setOf(KEY_VALUE_CENTS, KEY_ID, KEY_SOURCE)
    }
}
