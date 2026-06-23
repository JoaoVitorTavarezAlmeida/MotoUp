package com.example.motoup.ocr

import com.example.motoup.ui.format.formatMoney

object OcrValueParser {
    private val moneyTokenRegex = Regex("(?i)(r\\s*\\$|rs)")
    private val candidateRegex = Regex("(?i)(?:r\\s*\\$|rs)?\\s*([0-9][0-9\\s.,]{0,12})")
    private val rideAnchorRegex = Regex("(?i)\\bmoto\\b")
    private val displacementFeeRegex = Regex("(?i)taxa\\s+de\\s+deslocamento")

    fun parseRideValue(rawText: String): ParsedMoneyResult {
        val normalized = rawText
            .replace("O", "0")
            .replace("o", "0")
            .replace("|", "1")
            .replace("\u00A0", " ")
            .trim()

        val priority = candidateRegex.findAll(normalized)
            .map { match ->
                val before = normalized.take(match.range.first).takeLast(8)
                val hasMoneyToken = moneyTokenRegex.containsMatchIn(before) ||
                    moneyTokenRegex.containsMatchIn(match.value)
                match.groupValues.getOrNull(1).orEmpty() to hasMoneyToken
            }
            .sortedByDescending { it.second }
            .toList()

        val candidates = priority.ifEmpty { listOf(normalized to false) }
        candidates.forEach { (candidate, hasMoneyToken) ->
            val digits = candidate.filter(Char::isDigit).trimStart('0')
            if (digits.length >= 3) {
                val cents = digits.toLongOrNull() ?: return@forEach
                return ParsedMoneyResult(
                    success = true,
                    valueInCents = cents,
                    formattedValue = formatMoney(cents),
                    rawText = rawText,
                    confidence = if (hasMoneyToken) 0.92f else 0.62f,
                )
            }
            if (digits.isNotBlank() && hasMoneyToken) {
                return ParsedMoneyResult(
                    success = false,
                    valueInCents = null,
                    formattedValue = null,
                    rawText = rawText,
                    confidence = 0.35f,
                    reason = "Valor curto demais para separar centavos com seguranca.",
                )
            }
        }

        return ParsedMoneyResult(
            success = false,
            valueInCents = null,
            formattedValue = null,
            rawText = rawText,
            confidence = 0f,
            reason = "Nenhum valor monetario reconhecido.",
        )
    }

    fun extractPrimaryRideValue(
        recognizedLines: List<OcrLineResult>,
        anchorLabel: String = "Moto",
    ): ParsedMoneyResult? {
        recognizedLines.forEach { line ->
            log(
                "MotoUpOCR",
                "Linha OCR: text=${line.text}, top=${line.top}, left=${line.left}, width=${line.width}, height=${line.height}",
            )
        }

        val anchorRegex = Regex("(?i)\\b${Regex.escape(anchorLabel)}\\b")
        val anchor = recognizedLines
            .filter { anchorRegex.containsMatchIn(it.text) || rideAnchorRegex.containsMatchIn(it.text) }
            .minByOrNull { it.top }
        val feeLine = recognizedLines
            .filter { displacementFeeRegex.containsMatchIn(it.text) }
            .minByOrNull { it.top }

        anchor?.let { log("MotoUpOCR", "Anchor Moto encontrada em y=${it.top}") }
        feeLine?.let { log("MotoUpOCR", "Linha Taxa encontrada em y=${it.top}") }

        val cardCenterX = estimateCardCenterX(recognizedLines)
        val cardWidth = estimateCardWidth(recognizedLines)
        val centerTolerance = (cardWidth * 0.32f).toInt().coerceAtLeast(80)
        val moneyCandidates = recognizedLines
            .filter { moneyTokenRegex.containsMatchIn(it.text) }
            .filter { line -> anchor?.let { line.centerY > it.bottom } ?: true }
            .filter { line -> feeLine?.let { line.centerY < it.top } ?: true }
            .filter { line -> kotlin.math.abs(line.centerX - cardCenterX) <= centerTolerance }

        log("MotoUpOCR", "Candidatos monetarios: ${moneyCandidates.map { it.text }}")
        val chosen = moneyCandidates
            .sortedWith(
                compareByDescending<OcrLineResult> { it.height }
                    .thenByDescending { it.area }
                    .thenBy { it.top }
            )
            .firstOrNull()

        chosen?.let { log("MotoUpOCR", "Valor principal escolhido: ${it.text}") }
        val parsed = chosen?.let { parseRideValue(it.text) }
        parsed?.let { log("MotoUpOCR", "Valor parseado final: ${it.formattedValue ?: it.reason}") }
        return parsed
    }

    private fun estimateCardCenterX(lines: List<OcrLineResult>): Int {
        if (lines.isEmpty()) return 0
        val left = lines.minOf { it.left }
        val right = lines.maxOf { it.right }
        return left + (right - left) / 2
    }

    private fun estimateCardWidth(lines: List<OcrLineResult>): Int {
        if (lines.isEmpty()) return 0
        return lines.maxOf { it.right } - lines.minOf { it.left }
    }

    private fun log(tag: String, message: String) {
        runCatching { android.util.Log.d(tag, message) }
    }
}
