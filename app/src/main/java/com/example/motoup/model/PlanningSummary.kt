package com.example.motoup.model

data class PlanningSummary(
    val goal: PlanningGoal? = null,
    val weeklyGoal: WeeklyGoal = WeeklyGoal(targetCents = 0L),
    val weeklyIncomeCents: Long = 0L,
    val reserveGoal: ReserveGoal = ReserveGoal(targetCents = 0L, currentCents = 0L),
    val goalMovements: List<PlanningMovement> = emptyList(),
    val reserveMovements: List<PlanningMovement> = emptyList(),
    val commitments: List<Commitment> = emptyList(),
    val commitmentPayments: Map<Long, List<CommitmentPayment>> = emptyMap(),
    val projection: PlanningProjection = PlanningProjection(),
)
