package com.example.motoup.model

data class CategoryEntity(
    val id: Long = 0,
    val name: String,
    val type: TransactionType,
)
