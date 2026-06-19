package com.example.motoup.ui.format

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private val brazilLocale = Locale.forLanguageTag("pt-BR")
private val moneyFormatter = NumberFormat.getCurrencyInstance(brazilLocale)
private val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", brazilLocale)
private val dateOnlyFormatter = SimpleDateFormat("dd/MM/yyyy", brazilLocale)

fun formatMoney(cents: Long): String = moneyFormatter.format(cents / 100.0)

fun formatDateTime(millis: Long): String = dateFormatter.format(Date(millis))

fun formatDate(millis: Long): String = dateOnlyFormatter.format(Date(millis))

fun parseMoneyToCents(input: String): Long? {
    val cleaned = input
        .trim()
        .replace("R$", "", ignoreCase = true)
        .replace(" ", "")
        .replace("\u00A0", "")
        .filter { it.isDigit() || it == ',' || it == '.' }
    if (cleaned.isBlank()) return null

    val decimalSeparatorIndex = maxOf(cleaned.lastIndexOf('.'), cleaned.lastIndexOf(','))
    val normalized = if (decimalSeparatorIndex >= 0) {
        val integerPart = cleaned
            .substring(0, decimalSeparatorIndex)
            .filter(Char::isDigit)
            .ifBlank { "0" }
        val decimalPart = cleaned
            .substring(decimalSeparatorIndex + 1)
            .filter(Char::isDigit)
        if (decimalPart.isBlank()) return null
        "$integerPart.$decimalPart"
    } else {
        cleaned.filter(Char::isDigit)
    }
    if (normalized.isBlank()) return null
    val value = normalized.toDoubleOrNull() ?: return null
    val cents = (value * 100).roundToLong()
    return cents.takeIf { it > 0L }
}

fun parseDecimalToMilli(input: String): Long? {
    val normalized = input.trim().replace(",", ".")
    if (normalized.isBlank()) return null
    val value = normalized.toDoubleOrNull() ?: return null
    return (value * 1000).roundToLong().takeIf { it > 0L }
}

fun formatLiters(litersMilli: Long): String = String.format(brazilLocale, "%.3f L", litersMilli / 1000.0)

fun formatAverageKmPerLiter(average: Double?): String =
    average?.let { String.format(brazilLocale, "%.1f km/l", it) } ?: "--"
