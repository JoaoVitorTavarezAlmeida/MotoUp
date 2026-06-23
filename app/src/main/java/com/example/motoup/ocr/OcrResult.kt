package com.example.motoup.ocr

data class OcrResult(
    val rawText: String,
    val parsed: ParsedMoneyResult,
)

data class ParsedMoneyResult(
    val success: Boolean,
    val valueInCents: Long?,
    val formattedValue: String?,
    val rawText: String,
    val confidence: Float,
    val reason: String? = null,
)

data class OcrLineResult(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val area: Int get() = width * height
    val centerX: Int get() = left + width / 2
    val centerY: Int get() = top + height / 2
}
