package com.example.motoup.model

data class PlanningGoal(
    val id: Long = CURRENT_GOAL_ID,
    val name: String,
    val targetCents: Long,
    val currentCents: Long,
    val note: String,
) {
    companion object {
        const val CURRENT_GOAL_ID = 1L
    }
}
