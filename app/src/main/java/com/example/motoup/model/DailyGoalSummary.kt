package com.example.motoup.model

data class DailyGoalSummary(
    val targetCents: Long = DEFAULT_TARGET_CENTS,
    val countedIncomeCents: Long = 0,
    val totalIncomeCents: Long = 0,
    val enabledToday: Boolean = true,
) {
    val remainingCents: Long
        get() = (targetCents - countedIncomeCents).coerceAtLeast(0)

    val isReached: Boolean
        get() = enabledToday && countedIncomeCents >= targetCents

    companion object {
        const val DEFAULT_TARGET_CENTS = 15000L
    }
}
