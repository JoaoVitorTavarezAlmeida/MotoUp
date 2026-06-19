package com.example.motoup.model

data class PlanningProjection(
    val remainingCents: Long = 0,
    val averageDailyCents: Long = 0,
) {
    val estimatedDays: Long?
        get() = if (remainingCents <= 0L) 0L else if (averageDailyCents <= 0L) null else (remainingCents + averageDailyCents - 1) / averageDailyCents
}
