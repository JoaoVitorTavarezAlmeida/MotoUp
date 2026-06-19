package com.example.motoup.viewmodel

import com.example.motoup.model.CashSummary
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.CategoryTotal
import com.example.motoup.model.DailyGoalSummary
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionSortOrder
import com.example.motoup.model.defaultPeriodFilter

data class MotoUpUiState(
    val summary: CashSummary = CashSummary(),
    val dailyGoal: DailyGoalSummary = DailyGoalSummary(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val page: Int = 0,
    val totalItems: Int = 0,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST_FIRST,
    val periodFilter: PeriodFilter = defaultPeriodFilter(),
) {
    val pageCount: Int
        get() = if (totalItems == 0) 1 else ((totalItems - 1) / PAGE_SIZE) + 1

    companion object {
        const val PAGE_SIZE = 10
    }
}
