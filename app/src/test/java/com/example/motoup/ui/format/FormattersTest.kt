package com.example.motoup.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun parseMoneyToCents_acceptsDotAndCommaAsDecimalSeparator() {
        assertEquals(50L, parseMoneyToCents("0.50"))
        assertEquals(50L, parseMoneyToCents("0,50"))
        assertEquals(199L, parseMoneyToCents("1.99"))
        assertEquals(199L, parseMoneyToCents("1,99"))
        assertEquals(1290L, parseMoneyToCents("12.90"))
        assertEquals(1290L, parseMoneyToCents("12,90"))
        assertEquals(10000L, parseMoneyToCents("100"))
        assertEquals(10000L, parseMoneyToCents("100.00"))
        assertEquals(10000L, parseMoneyToCents("100,00"))
    }
}
