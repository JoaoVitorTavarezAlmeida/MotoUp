package com.example.motoup.model

enum class PlanningMovementType {
    GOAL,
    RESERVE;

    companion object {
        fun fromStorage(value: String): PlanningMovementType = valueOf(value)
    }
}
