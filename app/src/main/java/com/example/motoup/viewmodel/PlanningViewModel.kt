package com.example.motoup.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.motoup.model.Commitment
import com.example.motoup.model.PlanningGoal
import com.example.motoup.model.PlanningMovementType
import com.example.motoup.model.PlanningSummary
import com.example.motoup.model.ReserveGoal
import com.example.motoup.model.WeeklyGoal
import com.example.motoup.repository.PlanningRepository

class PlanningViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlanningRepository(application)

    var uiState by mutableStateOf(PlanningSummary())
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = repository.getSummary()
    }

    fun saveGoal(name: String, targetCents: Long, note: String) {
        repository.saveGoal(
            PlanningGoal(
                name = name.trim(),
                targetCents = targetCents,
                currentCents = 0L,
                note = note.trim(),
            )
        )
        refresh()
    }

    fun saveWeeklyGoal(targetCents: Long, onlyDailyGoalEntries: Boolean) {
        repository.saveWeeklyGoal(WeeklyGoal(targetCents = targetCents, onlyDailyGoalEntries = onlyDailyGoalEntries))
        refresh()
    }

    fun saveReserveGoal(targetCents: Long) {
        repository.saveReserveGoal(ReserveGoal(targetCents = targetCents, currentCents = 0L))
        refresh()
    }

    fun addGoalMovement(amountCents: Long, description: String, createdAtMillis: Long) {
        repository.addPlanningMovement(PlanningMovementType.GOAL, amountCents, description, createdAtMillis)
        refresh()
    }

    fun addReserveMovement(amountCents: Long, description: String, createdAtMillis: Long) {
        repository.addPlanningMovement(PlanningMovementType.RESERVE, amountCents, description, createdAtMillis)
        refresh()
    }

    fun saveCommitment(
        id: Long?,
        name: String,
        installmentCents: Long,
        totalInstallments: Int,
        firstDueMillis: Long,
        note: String,
        createCashExpense: Boolean,
    ): Boolean {
        val saved = repository.saveCommitment(
            Commitment(
                id = id ?: 0L,
                name = name.trim(),
                installmentCents = installmentCents,
                totalInstallments = totalInstallments,
                firstDueMillis = firstDueMillis,
                note = note.trim(),
                createCashExpense = createCashExpense,
            )
        )
        refresh()
        return saved
    }

    fun deleteCommitment(id: Long): Boolean {
        val deleted = repository.deleteCommitment(id)
        refresh()
        return deleted
    }

    fun payCommitmentInstallment(id: Long): Boolean {
        val paid = repository.payCommitmentInstallment(id)
        refresh()
        return paid
    }

    fun undoLastPlanningAction(): Boolean {
        val undone = repository.undoLastPlanningAction()
        refresh()
        return undone
    }

}
