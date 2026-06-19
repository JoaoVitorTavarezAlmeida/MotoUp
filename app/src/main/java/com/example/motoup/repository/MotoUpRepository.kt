package com.example.motoup.repository

import android.content.Context
import com.example.motoup.dao.CategoryDao
import com.example.motoup.dao.TransactionDao
import com.example.motoup.database.MotoUpDatabase
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.DateRange
import com.example.motoup.model.DailyGoalSummary
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionSortOrder
import com.example.motoup.model.TransactionType
import java.util.ArrayDeque
import java.util.Calendar

class MotoUpRepository(context: Context) {
    private val helper = MotoUpDatabase(context.applicationContext)
    private val undoStack = ArrayDeque<UndoAction>()
    private val categoryUndoStack = ArrayDeque<CategoryEntity>()

    fun getCategories(): List<CategoryEntity> = writableCategoryDao().getAll()

    fun getCategories(type: TransactionType): List<CategoryEntity> = writableCategoryDao().getByType(type)

    fun saveCategory(category: CategoryEntity) {
        val db = helper.writableDatabase
        val dao = CategoryDao(db)
        if (category.id == 0L) dao.insert(category) else dao.update(category)
    }

    fun deleteCategory(categoryId: Long) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val dao = CategoryDao(db)
            val previous = dao.getById(categoryId)
            if (previous != null) {
                categoryUndoStack.addLast(previous)
                dao.delete(categoryId)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun undoLastCategoryDelete(): Boolean {
        val category = categoryUndoStack.pollLast() ?: return false
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            CategoryDao(db).insert(category)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return true
    }

    fun saveNewTransaction(transaction: TransactionEntity): Long {
        val db = helper.writableDatabase
        var newId = 0L
        db.beginTransaction()
        try {
            newId = TransactionDao(db).insert(transaction)
            undoStack.addLast(UndoAction.CreatedTransaction(newId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return newId
    }

    fun updateTransaction(transaction: TransactionEntity) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val dao = TransactionDao(db)
            val previous = dao.getById(transaction.id)
            if (previous != null) {
                undoStack.addLast(UndoAction.UpdatedTransaction(previous))
                dao.update(transaction)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTransaction(transactionId: Long) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val dao = TransactionDao(db)
            val previous = dao.getById(transactionId)
            if (previous != null) {
                undoStack.addLast(UndoAction.DeletedTransaction(previous))
                dao.delete(transactionId)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun undoLastTransactionAction(): Boolean {
        val action = undoStack.pollLast() ?: return false
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val dao = TransactionDao(db)
            when (action) {
                is UndoAction.CreatedTransaction -> dao.delete(action.transactionId)
                is UndoAction.UpdatedTransaction -> dao.insert(action.previous)
                is UndoAction.DeletedTransaction -> dao.insert(action.previous)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return true
    }

    fun getTransaction(transactionId: Long): TransactionEntity? = writableTransactionDao().getById(transactionId)

    fun getTransactions(page: Int, pageSize: Int, sortOrder: TransactionSortOrder, dateRange: DateRange) =
        writableTransactionDao().getPage(page, pageSize, sortOrder, dateRange)

    fun getTransactionCount(dateRange: DateRange): Int = writableTransactionDao().count(dateRange)

    fun getSummary(dateRange: DateRange) = writableTransactionDao().getSummary(dateRange)

    fun getCategoryTotals(dateRange: DateRange) = writableTransactionDao().getCategoryTotals(dateRange)

    fun getDailyGoalSummary(targetCents: Long, enabled: Boolean, activeWeekDays: Set<Int>): DailyGoalSummary {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val enabledToday = enabled && activeWeekDays.contains(start.get(Calendar.DAY_OF_WEEK))
        val end = (start.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val dao = writableTransactionDao()
        return DailyGoalSummary(
            targetCents = targetCents,
            enabledToday = enabledToday,
            countedIncomeCents = dao.getIncomeBetween(
                startMillis = start.timeInMillis,
                endMillis = end.timeInMillis,
                onlyDailyGoal = true,
            ),
            totalIncomeCents = dao.getIncomeBetween(
                startMillis = start.timeInMillis,
                endMillis = end.timeInMillis,
                onlyDailyGoal = false,
            ),
        )
    }

    private fun writableCategoryDao() = CategoryDao(helper.writableDatabase)

    private fun writableTransactionDao() = TransactionDao(helper.writableDatabase)
}
