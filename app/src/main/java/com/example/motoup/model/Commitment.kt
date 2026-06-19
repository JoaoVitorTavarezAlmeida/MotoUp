package com.example.motoup.model

data class Commitment(
    val id: Long = 0,
    val name: String,
    val installmentCents: Long,
    val totalInstallments: Int,
    val firstDueMillis: Long,
    val note: String,
    val createCashExpense: Boolean,
    val paidInstallments: Int = 0,
)
