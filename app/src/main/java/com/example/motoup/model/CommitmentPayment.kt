package com.example.motoup.model

data class CommitmentPayment(
    val id: Long = 0,
    val commitmentId: Long,
    val installmentNumber: Int,
    val dueDateMillis: Long,
    val paidAtMillis: Long,
    val transactionId: Long?,
)
