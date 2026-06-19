package com.example.motoup.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.motoup.model.FuelRecord
import com.example.motoup.model.MaintenanceRecord
import com.example.motoup.model.getDateRange
import com.example.motoup.repository.MaintenanceRepository
import com.example.motoup.repository.PreferencesRepository

class MaintenanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MaintenanceRepository(application)
    private val preferencesRepository = PreferencesRepository(application)

    var uiState by mutableStateOf(MaintenanceUiState())
        private set

    init {
        refresh()
    }

    fun refresh() {
        val periodFilter = preferencesRepository.getPreferences().periodFilter
        val dateRange = getDateRange(periodFilter)
        val fuelCount = repository.getFuelCount()
        val maintenanceCount = repository.getMaintenanceCount()
        val fuelPage = uiState.fuelPage.coerceIn(0, ((fuelCount - 1).coerceAtLeast(0) / MaintenanceUiState.PAGE_SIZE))
        val maintenancePage = uiState.maintenancePage.coerceIn(0, ((maintenanceCount - 1).coerceAtLeast(0) / MaintenanceUiState.PAGE_SIZE))

        uiState = uiState.copy(
            summary = repository.getSummary(dateRange),
            careItems = repository.getCareItems(),
            recentHistory = repository.getRecentHistory(MaintenanceUiState.PAGE_SIZE, dateRange),
            fuelRecords = repository.getFuelPage(fuelPage, MaintenanceUiState.PAGE_SIZE),
            maintenanceRecords = repository.getMaintenancePage(maintenancePage, MaintenanceUiState.PAGE_SIZE),
            fuelPage = fuelPage,
            fuelTotalItems = fuelCount,
            maintenancePage = maintenancePage,
            maintenanceTotalItems = maintenanceCount,
            periodFilter = periodFilter,
        )
    }

    fun getFuel(id: Long): FuelRecord? = repository.getFuel(id)

    fun getMaintenance(id: Long): MaintenanceRecord? = repository.getMaintenance(id)

    fun saveFuel(
        existingId: Long?,
        currentKm: Long,
        litersMilli: Long,
        totalCents: Long,
        fuelType: String,
        station: String,
        note: String,
        createdAtMillis: Long?,
        addToCash: Boolean,
    ): Boolean {
        val previous = existingId?.let { repository.getFuel(it) }
        val saved = repository.saveFuel(
            FuelRecord(
                id = existingId ?: 0L,
                currentKm = currentKm,
                litersMilli = litersMilli,
                totalCents = totalCents,
                fuelType = fuelType.trim(),
                station = station.trim(),
                note = note.trim(),
                createdAtMillis = createdAtMillis ?: previous?.createdAtMillis ?: System.currentTimeMillis(),
                averageKmPerLiter = previous?.averageKmPerLiter,
                costPerKmCents = previous?.costPerKmCents,
                transactionId = previous?.transactionId,
            ),
            addToCash,
        )
        refresh()
        return saved
    }

    fun saveMaintenance(
        existingId: Long?,
        currentKm: Long,
        type: String,
        description: String,
        totalCents: Long,
        note: String,
        createdAtMillis: Long?,
        addToCash: Boolean,
    ) {
        val previous = existingId?.let { repository.getMaintenance(it) }
        repository.saveMaintenance(
            MaintenanceRecord(
                id = existingId ?: 0L,
                currentKm = currentKm,
                type = type.trim(),
                description = description.trim(),
                totalCents = totalCents,
                note = note.trim(),
                createdAtMillis = createdAtMillis ?: previous?.createdAtMillis ?: System.currentTimeMillis(),
                transactionId = previous?.transactionId,
            ),
            addToCash,
        )
        refresh()
    }

    fun deleteFuel(id: Long, deleteLinkedCash: Boolean) {
        repository.deleteFuel(id, deleteLinkedCash)
        refresh()
    }

    fun deleteMaintenance(id: Long, deleteLinkedCash: Boolean) {
        repository.deleteMaintenance(id, deleteLinkedCash)
        refresh()
    }

    fun undoLastAction(): Boolean {
        val result = repository.undoLastAction()
        refresh()
        return result
    }

    fun nextFuelPage() {
        if (uiState.fuelPage < uiState.fuelPageCount - 1) {
            uiState = uiState.copy(fuelPage = uiState.fuelPage + 1)
            refresh()
        }
    }

    fun previousFuelPage() {
        if (uiState.fuelPage > 0) {
            uiState = uiState.copy(fuelPage = uiState.fuelPage - 1)
            refresh()
        }
    }

    fun nextMaintenancePage() {
        if (uiState.maintenancePage < uiState.maintenancePageCount - 1) {
            uiState = uiState.copy(maintenancePage = uiState.maintenancePage + 1)
            refresh()
        }
    }

    fun previousMaintenancePage() {
        if (uiState.maintenancePage > 0) {
            uiState = uiState.copy(maintenancePage = uiState.maintenancePage - 1)
            refresh()
        }
    }
}
