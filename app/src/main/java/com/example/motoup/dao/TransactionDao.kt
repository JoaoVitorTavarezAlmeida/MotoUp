package com.example.motoup.dao

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.CashSummary
import com.example.motoup.model.CategoryTotal
import com.example.motoup.model.DateRange
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionSortOrder
import com.example.motoup.model.TransactionType

class TransactionDao(private val db: SQLiteDatabase) {
    fun insert(transaction: TransactionEntity): Long {
        val values = transaction.toContentValues(includeId = transaction.id > 0)
        return db.insertWithOnConflict("transactions", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun update(transaction: TransactionEntity) {
        val values = transaction.toContentValues(includeId = false)
        db.update("transactions", values, "id = ?", arrayOf(transaction.id.toString()))
    }

    fun delete(id: Long) {
        db.delete("transactions", "id = ?", arrayOf(id.toString()))
    }

    fun getById(id: Long): TransactionEntity? {
        val cursor = db.rawQuery(
            """
            SELECT id, type, category_id, category_name, amount_cents, description, created_at_millis, counts_for_daily_goal
            FROM transactions
            WHERE id = ?
            """.trimIndent(),
            arrayOf(id.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) it.toTransactionEntity() else null
        }
    }

    fun getPage(page: Int, pageSize: Int, sortOrder: TransactionSortOrder, dateRange: DateRange): List<TransactionEntity> {
        val direction = if (sortOrder == TransactionSortOrder.NEWEST_FIRST) "DESC" else "ASC"
        val offset = page.coerceAtLeast(0) * pageSize
        val cursor = db.rawQuery(
            """
            SELECT id, type, category_id, category_name, amount_cents, description, created_at_millis, counts_for_daily_goal
            FROM transactions
            WHERE created_at_millis >= ?
              AND created_at_millis < ?
            ORDER BY created_at_millis $direction, id $direction
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString(), pageSize.toString(), offset.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toTransactionEntity())
            }
        }
    }

    fun count(dateRange: DateRange): Int {
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM transactions WHERE created_at_millis >= ? AND created_at_millis < ?",
            arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    fun getSummary(dateRange: DateRange): CashSummary {
        val cursor = db.rawQuery(
            """
            SELECT type, COALESCE(SUM(amount_cents), 0)
            FROM transactions
            WHERE created_at_millis >= ?
              AND created_at_millis < ?
            GROUP BY type
            """.trimIndent(),
            arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString()),
        )
        var income = 0L
        var expense = 0L
        cursor.use {
            while (it.moveToNext()) {
                when (TransactionType.fromStorage(it.getString(0))) {
                    TransactionType.INCOME -> income = it.getLong(1)
                    TransactionType.EXPENSE -> expense = it.getLong(1)
                }
            }
        }
        return CashSummary(incomeCents = income, expenseCents = expense)
    }

    fun getCategoryTotals(dateRange: DateRange): List<CategoryTotal> {
        val cursor = db.rawQuery(
            """
            SELECT category_name, type, COALESCE(SUM(amount_cents), 0) AS total
            FROM transactions
            WHERE created_at_millis >= ?
              AND created_at_millis < ?
            GROUP BY category_name, type
            ORDER BY type, total DESC
            """.trimIndent(),
            arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        CategoryTotal(
                            categoryName = it.getString(0),
                            type = TransactionType.fromStorage(it.getString(1)),
                            totalCents = it.getLong(2),
                        )
                    )
                }
            }
        }
    }

    fun getIncomeBetween(startMillis: Long, endMillis: Long, onlyDailyGoal: Boolean): Long {
        val dailyGoalClause = if (onlyDailyGoal) "AND counts_for_daily_goal = 1" else ""
        val cursor = db.rawQuery(
            """
            SELECT COALESCE(SUM(amount_cents), 0)
            FROM transactions
            WHERE type = ?
              AND created_at_millis >= ?
              AND created_at_millis < ?
              $dailyGoalClause
            """.trimIndent(),
            arrayOf(TransactionType.INCOME.name, startMillis.toString(), endMillis.toString()),
        )
        return cursor.use {
            if (it.moveToFirst()) it.getLong(0) else 0L
        }
    }

    fun getAverageDailyIncomeCents(): Long {
        val cursor = db.rawQuery(
            """
            SELECT COALESCE(SUM(day_total), 0), COUNT(*)
            FROM (
                SELECT date(created_at_millis / 1000, 'unixepoch', 'localtime') AS day,
                       SUM(amount_cents) AS day_total
                FROM transactions
                WHERE type = ?
                GROUP BY day
            )
            """.trimIndent(),
            arrayOf(TransactionType.INCOME.name),
        )
        return cursor.use {
            if (it.moveToFirst()) {
                val total = it.getLong(0)
                val days = it.getLong(1)
                if (days > 0L) total / days else 0L
            } else {
                0L
            }
        }
    }

    private fun TransactionEntity.toContentValues(includeId: Boolean): ContentValues =
        ContentValues().apply {
            if (includeId) put("id", id)
            put("type", type.name)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("category_name", categoryName)
            put("amount_cents", amountCents)
            put("description", description)
            put("created_at_millis", createdAtMillis)
            put("counts_for_daily_goal", if (countsForDailyGoal) 1 else 0)
        }

    private fun android.database.Cursor.toTransactionEntity(): TransactionEntity =
        TransactionEntity(
            id = getLong(0),
            type = TransactionType.fromStorage(getString(1)),
            categoryId = if (isNull(2)) null else getLong(2),
            categoryName = getString(3),
            amountCents = getLong(4),
            description = getString(5),
            createdAtMillis = getLong(6),
            countsForDailyGoal = getInt(7) == 1,
        )
}
