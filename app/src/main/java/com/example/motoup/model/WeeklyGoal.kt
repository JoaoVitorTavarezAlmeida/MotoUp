package com.example.motoup.model

data class WeeklyGoal(
    val id: Long = WEEKLY_ID,
    val targetCents: Long,
    val onlyDailyGoalEntries: Boolean = true,
) {
    companion object {
        const val WEEKLY_ID = 1L
    }
}
