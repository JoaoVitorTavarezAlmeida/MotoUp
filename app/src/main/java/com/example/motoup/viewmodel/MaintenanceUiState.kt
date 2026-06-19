package com.example.motoup.viewmodel

import com.example.motoup.model.FuelRecord
import com.example.motoup.model.MaintenanceCare
import com.example.motoup.model.MaintenanceHistoryItem
import com.example.motoup.model.MaintenanceRecord
import com.example.motoup.model.MotorcycleSummary
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.defaultPeriodFilter

data class MaintenanceUiState(
    val summary: MotorcycleSummary = MotorcycleSummary(),
    val careItems: List<MaintenanceCare> = emptyList(),
    val recentHistory: List<MaintenanceHistoryItem> = emptyList(),
    val fuelRecords: List<FuelRecord> = emptyList(),
    val maintenanceRecords: List<MaintenanceRecord> = emptyList(),
    val fuelPage: Int = 0,
    val fuelTotalItems: Int = 0,
    val maintenancePage: Int = 0,
    val maintenanceTotalItems: Int = 0,
    val periodFilter: PeriodFilter = defaultPeriodFilter(),
) {
    val fuelPageCount: Int
        get() = if (fuelTotalItems == 0) 1 else ((fuelTotalItems - 1) / PAGE_SIZE) + 1

    val maintenancePageCount: Int
        get() = if (maintenanceTotalItems == 0) 1 else ((maintenanceTotalItems - 1) / PAGE_SIZE) + 1

    companion object {
        const val PAGE_SIZE = 10
    }
}
