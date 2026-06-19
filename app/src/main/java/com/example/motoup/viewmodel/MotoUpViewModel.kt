package com.example.motoup.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.motoup.model.AppPreferences
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionSortOrder
import com.example.motoup.model.TransactionType
import com.example.motoup.model.getDateRange
import com.example.motoup.repository.MotoUpRepository
import com.example.motoup.repository.PreferencesRepository

class MotoUpViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MotoUpRepository(application)
    private val preferencesRepository = PreferencesRepository(application)

    var uiState by mutableStateOf(MotoUpUiState())
        private set

    init {
        refreshFinancialData()
    }

    fun refreshFinancialData(preferences: AppPreferences? = null) {
        val appPreferences = preferences ?: preferencesRepository.getPreferences()
        val dateRange = getDateRange(appPreferences.reportPeriod)
        val count = repository.getTransactionCount(dateRange)
        val page = uiState.page.coerceIn(0, ((count - 1).coerceAtLeast(0) / MotoUpUiState.PAGE_SIZE))
        uiState = uiState.copy(
            summary = repository.getSummary(dateRange),
            dailyGoal = repository.getDailyGoalSummary(
                targetCents = appPreferences.dailyGoalCents,
                enabled = appPreferences.dailyGoalEnabled,
                activeWeekDays = appPreferences.activeWeekDays,
            ),
            categories = repository.getCategories(),
            transactions = repository.getTransactions(page, MotoUpUiState.PAGE_SIZE, uiState.sortOrder, dateRange),
            categoryTotals = repository.getCategoryTotals(dateRange),
            page = page,
            totalItems = count,
            reportPeriod = appPreferences.reportPeriod,
        )
    }

    fun setSortOrder(sortOrder: TransactionSortOrder) {
        uiState = uiState.copy(sortOrder = sortOrder, page = 0)
        refreshFinancialData()
    }

    fun nextPage() {
        if (uiState.page < uiState.pageCount - 1) {
            uiState = uiState.copy(page = uiState.page + 1)
            refreshFinancialData()
        }
    }

    fun previousPage() {
        if (uiState.page > 0) {
            uiState = uiState.copy(page = uiState.page - 1)
            refreshFinancialData()
        }
    }

    fun getTransaction(id: Long): TransactionEntity? = repository.getTransaction(id)

    fun saveTransaction(
        existingId: Long?,
        type: TransactionType,
        category: CategoryEntity,
        amountCents: Long,
        description: String,
        countsForDailyGoal: Boolean,
    ) {
        if (existingId == null) {
            repository.saveNewTransaction(
                TransactionEntity(
                    type = type,
                    categoryId = category.id,
                    categoryName = category.name,
                    amountCents = amountCents,
                    description = description.trim(),
                    createdAtMillis = System.currentTimeMillis(),
                    countsForDailyGoal = type == TransactionType.EXPENSE || countsForDailyGoal,
                )
            )
        } else {
            val previous = repository.getTransaction(existingId) ?: return
            repository.updateTransaction(
                previous.copy(
                    type = type,
                    categoryId = category.id,
                    categoryName = category.name,
                    amountCents = amountCents,
                    description = description.trim(),
                    countsForDailyGoal = type == TransactionType.EXPENSE || countsForDailyGoal,
                )
            )
        }
        refreshFinancialData()
    }

    fun deleteTransaction(id: Long) {
        repository.deleteTransaction(id)
        refreshFinancialData()
    }

    fun undoLastAction(): Boolean {
        val didUndo = repository.undoLastTransactionAction()
        refreshFinancialData()
        return didUndo
    }

    fun saveCategory(id: Long?, name: String, type: TransactionType) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        repository.saveCategory(CategoryEntity(id = id ?: 0L, name = cleanName, type = type))
        refreshFinancialData()
    }

    fun deleteCategory(id: Long) {
        repository.deleteCategory(id)
        refreshFinancialData()
    }

    fun undoLastCategoryDelete(): Boolean {
        val didUndo = repository.undoLastCategoryDelete()
        refreshFinancialData()
        return didUndo
    }
}
