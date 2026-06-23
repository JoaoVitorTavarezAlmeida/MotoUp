package com.example.motoup.ocr

data class PendingOcrRideSuggestion(
    val id: Long,
    val source: OcrTriggerSource,
    val packageName: String?,
    val appName: String?,
    val detectedValueInCents: Long,
    val formattedValue: String,
    val rawOcrText: String,
    val detectedAt: Long,
)

enum class OcrTriggerSource {
    MANUAL_MODO_RUA,
    ACCESSIBILITY_TRIGGER,
    QUICK_SETTINGS_TILE,
}
