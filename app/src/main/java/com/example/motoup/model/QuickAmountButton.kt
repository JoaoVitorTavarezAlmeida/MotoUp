package com.example.motoup.model

data class QuickAmountButton(
    val amountCents: Long,
    val type: QuickAmountType = QuickAmountType.BOTH,
)

enum class QuickAmountType(val label: String) {
    INCOME("Entrada"),
    EXPENSE("Saida"),
    BOTH("Ambos");

    fun accepts(type: TransactionType): Boolean =
        this == BOTH ||
            (this == INCOME && type == TransactionType.INCOME) ||
            (this == EXPENSE && type == TransactionType.EXPENSE)
}
