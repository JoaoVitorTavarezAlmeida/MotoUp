package com.example.motoup.model

data class MaintenanceCare(
    val title: String,
    val intervalKm: Long,
    val lastKm: Long?,
    val nextKm: Long?,
    val remainingKm: Long?,
)
