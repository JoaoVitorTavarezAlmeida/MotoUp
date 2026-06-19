package com.example.motoup.model

data class CategoryTotal(
    val categoryName: String,
    val type: TransactionType,
    val totalCents: Long,
)
