package com.example.motoup.model

data class CashSummary(
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
) {
    val balanceCents: Long
        get() = incomeCents - expenseCents
}
