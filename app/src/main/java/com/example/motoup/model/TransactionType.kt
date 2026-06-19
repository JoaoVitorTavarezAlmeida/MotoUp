package com.example.motoup.model

enum class TransactionType(val label: String) {
    INCOME("Entrada"),
    EXPENSE("Saída");

    companion object {
        fun fromStorage(value: String): TransactionType = valueOf(value)
    }
}
