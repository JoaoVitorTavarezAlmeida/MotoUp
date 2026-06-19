package com.example.motoup.repository

import android.content.Context
import com.example.motoup.dao.CategoryDao
import com.example.motoup.dao.PlanningDao
import com.example.motoup.dao.TransactionDao
import com.example.motoup.database.MotoUpDatabase
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.Commitment
import com.example.motoup.model.CommitmentPayment
import com.example.motoup.model.PlanningGoal
import com.example.motoup.model.PlanningMovement
import com.example.motoup.model.PlanningMovementType
import com.example.motoup.model.PlanningProjection
import com.example.motoup.model.PlanningSummary
import com.example.motoup.model.ReserveGoal
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionType
import com.example.motoup.model.WeeklyGoal
import java.util.Calendar

class PlanningRepository(context: Context) {
    private val helper = MotoUpDatabase(context.applicationContext)
    private var lastUndoAction: PlanningUndoAction? = null

    fun getSummary(): PlanningSummary {
        val db = helper.writableDatabase
        val planningDao = PlanningDao(db)
        val transactionDao = TransactionDao(db)
        val goal = planningDao.getGoal()
        val goalCurrent = planningDao.getMovementTotal(PlanningMovementType.GOAL)
        val reserveCurrent = planningDao.getMovementTotal(PlanningMovementType.RESERVE)
        val weeklyGoal = planningDao.getWeeklyGoal()
        val week = currentWeekRange()
        val weeklyIncome = transactionDao.getIncomeBetween(
            startMillis = week.first,
            endMillis = week.second,
            onlyDailyGoal = weeklyGoal.onlyDailyGoalEntries,
        )
        val averageDailyIncome = transactionDao.getAverageDailyIncomeCents()
        val remaining = goal?.let { (it.targetCents - goalCurrent).coerceAtLeast(0L) } ?: 0L
        val commitments = planningDao.getCommitments()
        return PlanningSummary(
            goal = goal?.copy(currentCents = goalCurrent),
            weeklyGoal = weeklyGoal,
            weeklyIncomeCents = weeklyIncome,
            reserveGoal = planningDao.getReserveGoal().copy(currentCents = reserveCurrent),
            goalMovements = planningDao.getMovements(PlanningMovementType.GOAL),
            reserveMovements = planningDao.getMovements(PlanningMovementType.RESERVE),
            commitments = commitments,
            commitmentPayments = commitments.associate { it.id to planningDao.getCommitmentPayments(it.id) },
            projection = PlanningProjection(
                remainingCents = remaining,
                averageDailyCents = averageDailyIncome,
            ),
        )
    }

    fun saveGoal(goal: PlanningGoal) {
        PlanningDao(helper.writableDatabase).saveGoal(goal.copy(currentCents = 0L))
    }

    fun saveWeeklyGoal(goal: WeeklyGoal) {
        PlanningDao(helper.writableDatabase).saveWeeklyGoal(goal)
    }

    fun saveReserveGoal(goal: ReserveGoal) {
        PlanningDao(helper.writableDatabase).saveReserveGoal(goal.copy(currentCents = 0L))
    }

    fun addPlanningMovement(type: PlanningMovementType, amountCents: Long, description: String, createdAtMillis: Long): Long {
        val db = helper.writableDatabase
        val id = db.transaction {
            PlanningDao(db).insertMovement(
                PlanningMovement(
                    type = type,
                    amountCents = amountCents,
                    description = description.trim(),
                    createdAtMillis = createdAtMillis,
                )
            )
        }
        lastUndoAction = PlanningUndoAction.DeleteMovement(id)
        return id
    }

    fun saveCommitment(commitment: Commitment): Boolean {
        val db = helper.writableDatabase
        return db.transaction {
            val planningDao = PlanningDao(db)
            val previous = if (commitment.id > 0) planningDao.getCommitment(commitment.id) else null
            if (previous != null && commitment.totalInstallments < previous.paidInstallments) {
                return@transaction false
            }

            val commitmentToSave = commitment.copy(
                name = commitment.name.trim(),
                note = commitment.note.trim(),
                paidInstallments = previous?.paidInstallments ?: commitment.paidInstallments,
            )
            planningDao.saveCommitment(commitmentToSave)
            if (previous != null) {
                lastUndoAction = PlanningUndoAction.RestoreEditedCommitment(previous)
            }
            true
        }
    }

    fun deleteCommitment(commitmentId: Long): Boolean {
        val db = helper.writableDatabase
        val undoAction = db.transaction {
            val planningDao = PlanningDao(db)
            val commitment = planningDao.getCommitment(commitmentId) ?: return@transaction null
            val payments = planningDao.getCommitmentPayments(commitmentId, Int.MAX_VALUE)
            planningDao.deleteCommitmentPayments(commitmentId)
            planningDao.deleteCommitment(commitmentId)
            PlanningUndoAction.RestoreDeletedCommitment(commitment, payments)
        } ?: return false
        lastUndoAction = undoAction
        return true
    }

    fun payCommitmentInstallment(commitmentId: Long): Boolean {
        val db = helper.writableDatabase
        val undo = db.transaction {
            val planningDao = PlanningDao(db)
            val commitment = planningDao.getCommitment(commitmentId) ?: return@transaction null
            if (commitment.paidInstallments >= commitment.totalInstallments) return@transaction null

            val nextInstallment = commitment.paidInstallments + 1
            val transactionId = if (commitment.createCashExpense) {
                val category = ensureExpenseCategory(db, "Compromissos")
                TransactionDao(db).insert(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        categoryId = category.id,
                        categoryName = category.name,
                        amountCents = commitment.installmentCents,
                        description = "${commitment.name} $nextInstallment/${commitment.totalInstallments}",
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
            } else {
                null
            }
            val paymentId = planningDao.insertCommitmentPayment(
                CommitmentPayment(
                    commitmentId = commitment.id,
                    installmentNumber = nextInstallment,
                    dueDateMillis = addMonths(commitment.firstDueMillis, nextInstallment - 1),
                    paidAtMillis = System.currentTimeMillis(),
                    transactionId = transactionId,
                )
            )
            planningDao.updateCommitmentPaidInstallments(commitment.id, nextInstallment)
            PlanningUndoAction.UndoPayment(
                commitmentId = commitment.id,
                previousPaidInstallments = commitment.paidInstallments,
                paymentId = paymentId,
                transactionId = transactionId,
            )
        } ?: return false

        lastUndoAction = undo
        return true
    }

    fun undoLastPlanningAction(): Boolean {
        val action = lastUndoAction ?: return false
        val db = helper.writableDatabase
        db.transaction {
            val planningDao = PlanningDao(db)
            when (action) {
                is PlanningUndoAction.DeleteMovement -> planningDao.deleteMovement(action.movementId)
                is PlanningUndoAction.UndoPayment -> {
                    planningDao.deleteCommitmentPayment(action.paymentId)
                    planningDao.updateCommitmentPaidInstallments(action.commitmentId, action.previousPaidInstallments)
                    action.transactionId?.let { TransactionDao(db).delete(it) }
                }
                is PlanningUndoAction.RestoreEditedCommitment -> {
                    planningDao.saveCommitment(action.previous)
                }
                is PlanningUndoAction.RestoreDeletedCommitment -> {
                    planningDao.saveCommitment(action.commitment)
                    action.payments.forEach { planningDao.insertCommitmentPayment(it) }
                }
            }
        }
        lastUndoAction = null
        return true
    }

    private fun currentWeekRange(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.getInstance().firstDayOfWeek
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        return start.timeInMillis to end.timeInMillis
    }

    private fun ensureExpenseCategory(db: android.database.sqlite.SQLiteDatabase, name: String): CategoryEntity {
        val categoryDao = CategoryDao(db)
        categoryDao.getByType(TransactionType.EXPENSE).firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        categoryDao.insert(CategoryEntity(name = name, type = TransactionType.EXPENSE))
        return categoryDao.getByType(TransactionType.EXPENSE).first { it.name.equals(name, ignoreCase = true) }
    }

    private fun addMonths(startMillis: Long, months: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, months)
        }.timeInMillis

    private inline fun <T> android.database.sqlite.SQLiteDatabase.transaction(block: () -> T): T {
        beginTransaction()
        return try {
            val result = block()
            setTransactionSuccessful()
            result
        } finally {
            endTransaction()
        }
    }

    private sealed interface PlanningUndoAction {
        data class DeleteMovement(val movementId: Long) : PlanningUndoAction
        data class UndoPayment(
            val commitmentId: Long,
            val previousPaidInstallments: Int,
            val paymentId: Long,
            val transactionId: Long?,
        ) : PlanningUndoAction
        data class RestoreEditedCommitment(val previous: Commitment) : PlanningUndoAction
        data class RestoreDeletedCommitment(
            val commitment: Commitment,
            val payments: List<CommitmentPayment>,
        ) : PlanningUndoAction
    }
}
