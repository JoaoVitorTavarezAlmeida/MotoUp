package com.example.motoup.model

data class PlanningMovement(
    val id: Long = 0,
    val type: PlanningMovementType,
    val amountCents: Long,
    val description: String,
    val createdAtMillis: Long,
)
