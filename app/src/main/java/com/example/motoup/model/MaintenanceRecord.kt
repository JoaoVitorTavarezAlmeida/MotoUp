package com.example.motoup.model

data class MaintenanceRecord(
    val id: Long = 0,
    val currentKm: Long,
    val type: String,
    val description: String,
    val totalCents: Long,
    val note: String,
    val createdAtMillis: Long,
    val transactionId: Long?,
)
