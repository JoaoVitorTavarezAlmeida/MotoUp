package com.example.motoup.model

data class TransactionEntity(
    val id: Long = 0,
    val type: TransactionType,
    val categoryId: Long?,
    val categoryName: String,
    val amountCents: Long,
    val description: String,
    val createdAtMillis: Long,
    val countsForDailyGoal: Boolean = true,
)
