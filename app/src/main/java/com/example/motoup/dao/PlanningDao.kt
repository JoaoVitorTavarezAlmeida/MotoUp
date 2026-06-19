package com.example.motoup.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.Commitment
import com.example.motoup.model.CommitmentPayment
import com.example.motoup.model.PlanningGoal
import com.example.motoup.model.PlanningMovement
import com.example.motoup.model.PlanningMovementType
import com.example.motoup.model.ReserveGoal
import com.example.motoup.model.WeeklyGoal

class PlanningDao(private val db: SQLiteDatabase) {
    fun getGoal(): PlanningGoal? {
        val cursor = db.rawQuery(
            "SELECT id, name, target_cents, current_cents, note FROM planning_goal WHERE id = ?",
            arrayOf(PlanningGoal.CURRENT_GOAL_ID.toString()),
        )
        return cursor.use { if (it.moveToFirst()) it.toPlanningGoal() else null }
    }

    fun saveGoal(goal: PlanningGoal) {
        db.insertWithOnConflict("planning_goal", null, goal.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getWeeklyGoal(): WeeklyGoal {
        val cursor = db.rawQuery(
            "SELECT id, target_cents, only_daily_goal_entries FROM weekly_goal WHERE id = ?",
            arrayOf(WeeklyGoal.WEEKLY_ID.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) {
                WeeklyGoal(
                    id = it.getLong(0),
                    targetCents = it.getLong(1),
                    onlyDailyGoalEntries = it.getInt(2) == 1,
                )
            } else {
                WeeklyGoal(targetCents = 0L)
            }
        }
    }

    fun saveWeeklyGoal(goal: WeeklyGoal) {
        val values = ContentValues().apply {
            put("id", goal.id)
            put("target_cents", goal.targetCents)
            put("only_daily_goal_entries", if (goal.onlyDailyGoalEntries) 1 else 0)
        }
        db.insertWithOnConflict("weekly_goal", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getReserveGoal(): ReserveGoal {
        val cursor = db.rawQuery(
            "SELECT id, target_cents, current_cents FROM reserve_goal WHERE id = ?",
            arrayOf(ReserveGoal.RESERVE_ID.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) {
                ReserveGoal(id = it.getLong(0), targetCents = it.getLong(1), currentCents = it.getLong(2))
            } else {
                ReserveGoal(targetCents = 0L, currentCents = 0L)
            }
        }
    }

    fun saveReserveGoal(goal: ReserveGoal) {
        val values = ContentValues().apply {
            put("id", goal.id)
            put("target_cents", goal.targetCents)
            put("current_cents", goal.currentCents)
        }
        db.insertWithOnConflict("reserve_goal", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun insertMovement(movement: PlanningMovement): Long {
        val values = ContentValues().apply {
            put("type", movement.type.name)
            put("amount_cents", movement.amountCents)
            put("description", movement.description)
            put("created_at_millis", movement.createdAtMillis)
        }
        return db.insertWithOnConflict("planning_movements", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteMovement(id: Long) {
        db.delete("planning_movements", "id = ?", arrayOf(id.toString()))
    }

    fun getMovements(type: PlanningMovementType, limit: Int = 10): List<PlanningMovement> {
        val cursor = db.rawQuery(
            """
            SELECT id, type, amount_cents, description, created_at_millis
            FROM planning_movements
            WHERE type = ?
            ORDER BY created_at_millis DESC, id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(type.name, limit.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toPlanningMovement())
            }
        }
    }

    fun getMovementTotal(type: PlanningMovementType): Long {
        val cursor = db.rawQuery(
            "SELECT COALESCE(SUM(amount_cents), 0) FROM planning_movements WHERE type = ?",
            arrayOf(type.name),
        )
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    fun saveCommitment(commitment: Commitment): Long {
        val values = commitment.toContentValues(includeId = commitment.id > 0)
        return db.insertWithOnConflict("commitments", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCommitment(id: Long) {
        db.delete("commitments", "id = ?", arrayOf(id.toString()))
    }

    fun getCommitments(): List<Commitment> {
        val cursor = db.rawQuery(
            """
            SELECT id, name, installment_cents, total_installments, first_due_millis, note, create_cash_expense, paid_installments
            FROM commitments
            ORDER BY first_due_millis ASC, id ASC
            """.trimIndent(),
            emptyArray(),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toCommitment())
            }
        }
    }

    fun getCommitment(id: Long): Commitment? {
        val cursor = db.rawQuery(
            """
            SELECT id, name, installment_cents, total_installments, first_due_millis, note, create_cash_expense, paid_installments
            FROM commitments
            WHERE id = ?
            """.trimIndent(),
            arrayOf(id.toString()),
        )
        return cursor.use { if (it.moveToFirst()) it.toCommitment() else null }
    }

    fun updateCommitmentPaidInstallments(id: Long, paidInstallments: Int) {
        val values = ContentValues().apply { put("paid_installments", paidInstallments) }
        db.update("commitments", values, "id = ?", arrayOf(id.toString()))
    }

    fun insertCommitmentPayment(payment: CommitmentPayment): Long {
        val values = ContentValues().apply {
            if (payment.id > 0) put("id", payment.id)
            put("commitment_id", payment.commitmentId)
            put("installment_number", payment.installmentNumber)
            put("due_date_millis", payment.dueDateMillis)
            put("paid_at_millis", payment.paidAtMillis)
            if (payment.transactionId == null) putNull("transaction_id") else put("transaction_id", payment.transactionId)
        }
        return db.insertWithOnConflict("commitment_payments", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCommitmentPayment(id: Long) {
        db.delete("commitment_payments", "id = ?", arrayOf(id.toString()))
    }

    fun deleteCommitmentPayments(commitmentId: Long) {
        db.delete("commitment_payments", "commitment_id = ?", arrayOf(commitmentId.toString()))
    }

    fun getCommitmentPayments(commitmentId: Long, limit: Int = 10): List<CommitmentPayment> {
        val cursor = db.rawQuery(
            """
            SELECT id, commitment_id, installment_number, due_date_millis, paid_at_millis, transaction_id
            FROM commitment_payments
            WHERE commitment_id = ?
            ORDER BY paid_at_millis DESC, id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(commitmentId.toString(), limit.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toCommitmentPayment())
            }
        }
    }

    private fun PlanningGoal.toContentValues(): ContentValues =
        ContentValues().apply {
            put("id", id)
            put("name", name)
            put("target_cents", targetCents)
            put("current_cents", currentCents)
            put("note", note)
        }

    private fun Commitment.toContentValues(includeId: Boolean): ContentValues =
        ContentValues().apply {
            if (includeId) put("id", id)
            put("name", name)
            put("installment_cents", installmentCents)
            put("total_installments", totalInstallments)
            put("first_due_millis", firstDueMillis)
            put("note", note)
            put("create_cash_expense", if (createCashExpense) 1 else 0)
            put("paid_installments", paidInstallments)
        }

    private fun Cursor.toPlanningGoal(): PlanningGoal =
        PlanningGoal(
            id = getLong(0),
            name = getString(1),
            targetCents = getLong(2),
            currentCents = getLong(3),
            note = getString(4),
        )

    private fun Cursor.toPlanningMovement(): PlanningMovement =
        PlanningMovement(
            id = getLong(0),
            type = PlanningMovementType.fromStorage(getString(1)),
            amountCents = getLong(2),
            description = getString(3),
            createdAtMillis = getLong(4),
        )

    private fun Cursor.toCommitment(): Commitment =
        Commitment(
            id = getLong(0),
            name = getString(1),
            installmentCents = getLong(2),
            totalInstallments = getInt(3),
            firstDueMillis = getLong(4),
            note = getString(5),
            createCashExpense = getInt(6) == 1,
            paidInstallments = getInt(7),
        )

    private fun Cursor.toCommitmentPayment(): CommitmentPayment =
        CommitmentPayment(
            id = getLong(0),
            commitmentId = getLong(1),
            installmentNumber = getInt(2),
            dueDateMillis = getLong(3),
            paidAtMillis = getLong(4),
            transactionId = if (isNull(5)) null else getLong(5),
        )
}
