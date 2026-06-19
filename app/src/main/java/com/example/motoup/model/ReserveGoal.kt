package com.example.motoup.model

data class ReserveGoal(
    val id: Long = RESERVE_ID,
    val targetCents: Long,
    val currentCents: Long,
) {
    companion object {
        const val RESERVE_ID = 1L
    }
}
