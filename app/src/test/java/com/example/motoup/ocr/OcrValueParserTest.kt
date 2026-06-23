package com.example.motoup.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrValueParserTest {
    @Test
    fun parsesValuesAfterCurrencyToken() {
        assertParsed("R$ 12,90", 1290L)
        assertParsed("R$12,90", 1290L)
        assertParsed("R$ 1290", 1290L)
        assertParsed("R$ 850", 850L)
        assertParsed("R$ 1500", 1500L)
    }

    @Test
    fun parsesNumericFallbackWithLowerConfidence() {
        val result = OcrValueParser.parseRideValue("1290")

        assertTrue(result.success)
        assertEquals(1290L, result.valueInCents)
        assertTrue(result.confidence < 0.7f)
    }

    @Test
    fun marksShortCurrencyValuesAsAmbiguous() {
        val result = OcrValueParser.parseRideValue("R$ 8")

        assertFalse(result.success)
        assertEquals(null, result.valueInCents)
    }

    @Test
    fun extractsMainRideValueBetweenMotoAndDisplacementFee() {
        val result = OcrValueParser.extractPrimaryRideValue(
            listOf(
                OcrLineResult("Moto", 180, 80, 260, 110),
                OcrLineResult("R$8,50", 150, 125, 330, 180),
                OcrLineResult("Taxa de deslocamento R$0,62", 70, 220, 430, 248),
                OcrLineResult("4,93", 360, 85, 420, 110),
                OcrLineResult("5,2km", 80, 290, 150, 315),
            )
        )

        assertTrue(result?.reason.orEmpty(), result?.success == true)
        assertEquals(850L, result?.valueInCents)
    }

    @Test
    fun choosesLargestMoneyLineWhenMultipleMoneyCandidatesExist() {
        val result = OcrValueParser.extractPrimaryRideValue(
            listOf(
                OcrLineResult("Moto", 180, 80, 260, 110),
                OcrLineResult("R$0,62", 160, 125, 280, 150),
                OcrLineResult("R$8,50", 150, 155, 330, 210),
                OcrLineResult("Taxa de deslocamento", 70, 240, 300, 268),
            )
        )

        assertTrue(result?.reason.orEmpty(), result?.success == true)
        assertEquals(850L, result?.valueInCents)
    }

    private fun assertParsed(rawText: String, cents: Long) {
        val result = OcrValueParser.parseRideValue(rawText)

        assertTrue(result.reason.orEmpty(), result.success)
        assertEquals(cents, result.valueInCents)
    }
}
