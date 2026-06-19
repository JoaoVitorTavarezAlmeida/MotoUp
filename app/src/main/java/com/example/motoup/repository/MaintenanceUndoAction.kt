package com.example.motoup.repository

import com.example.motoup.model.FuelRecord
import com.example.motoup.model.MaintenanceRecord
import com.example.motoup.model.TransactionEntity

sealed interface MaintenanceUndoAction {
    data class CreatedFuel(val recordId: Long, val transactionId: Long?) : MaintenanceUndoAction
    data class UpdatedFuel(val previous: FuelRecord, val previousTransaction: TransactionEntity?) : MaintenanceUndoAction
    data class DeletedFuel(val previous: FuelRecord, val deletedTransaction: TransactionEntity?) : MaintenanceUndoAction
    data class CreatedMaintenance(val recordId: Long, val transactionId: Long?) : MaintenanceUndoAction
    data class UpdatedMaintenance(val previous: MaintenanceRecord, val previousTransaction: TransactionEntity?) : MaintenanceUndoAction
    data class DeletedMaintenance(val previous: MaintenanceRecord, val deletedTransaction: TransactionEntity?) : MaintenanceUndoAction
}
