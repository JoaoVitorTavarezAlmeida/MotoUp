package com.example.motoup.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.dao.CategoryDao
import com.example.motoup.dao.FuelRecordDao
import com.example.motoup.dao.MaintenanceRecordDao
import com.example.motoup.dao.TransactionDao
import com.example.motoup.database.MotoUpDatabase
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.DateRange
import com.example.motoup.model.FuelConsumptionCalculator
import com.example.motoup.model.FuelRecord
import com.example.motoup.model.MaintenanceCare
import com.example.motoup.model.MaintenanceHistoryItem
import com.example.motoup.model.MaintenanceRecord
import com.example.motoup.model.MotorcycleSummary
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionType
import java.util.ArrayDeque

class MaintenanceRepository(context: Context) {
    private val helper = MotoUpDatabase(context.applicationContext)
    private val undoStack = ArrayDeque<MaintenanceUndoAction>()

    fun getSummary(dateRange: DateRange): MotorcycleSummary {
        val db = helper.writableDatabase
        val fuelDao = FuelRecordDao(db)
        val maintenanceDao = MaintenanceRecordDao(db)
        val latestFuel = fuelDao.latest()
        val maxKm = maxOf(fuelDao.maxKm(), maintenanceDao.maxKm())
        val minFuelKm = fuelDao.minKm()
        return MotorcycleSummary(
            currentKm = maxKm,
            lastFuelCents = latestFuel?.totalCents ?: 0L,
            estimatedAverageKmPerLiter = fuelDao.latestAverage(),
            averageCostPerKmCents = fuelDao.latestCostPerKmCents(),
            totalMaintenanceCents = maintenanceDao.totalCents(),
            totalFuelCents = fuelDao.totalCents(),
            periodMaintenanceCents = maintenanceDao.totalCentsBetween(dateRange.startMillis, dateRange.endMillis),
            periodFuelCents = fuelDao.totalCentsBetween(dateRange.startMillis, dateRange.endMillis),
            registeredKm = if (minFuelKm > 0 && maxKm > minFuelKm) maxKm - minFuelKm else 0L,
        )
    }

    fun getCareItems(): List<MaintenanceCare> {
        val db = helper.writableDatabase
        val fuelDao = FuelRecordDao(db)
        val maintenanceDao = MaintenanceRecordDao(db)
        val currentKm = maxOf(fuelDao.maxKm(), maintenanceDao.maxKm())
        return careRules.map { rule ->
            val latest = maintenanceDao.latestByType(rule.storageName)
            val nextKm = latest?.currentKm?.plus(rule.intervalKm)
            MaintenanceCare(
                title = rule.title,
                intervalKm = rule.intervalKm,
                lastKm = latest?.currentKm,
                nextKm = nextKm,
                remainingKm = nextKm?.minus(currentKm),
            )
        }
    }

    fun getRecentHistory(limit: Int, dateRange: DateRange): List<MaintenanceHistoryItem> {
        val db = helper.writableDatabase
        return (
            FuelRecordDao(db).getRecent(limit, dateRange).map { MaintenanceHistoryItem.Fuel(it) } +
                MaintenanceRecordDao(db).getRecent(limit, dateRange).map { MaintenanceHistoryItem.Service(it) }
            )
            .sortedWith(compareByDescending<MaintenanceHistoryItem> { it.createdAtMillis }.thenByDescending { it.id })
            .take(limit)
    }

    fun getFuelPage(page: Int, pageSize: Int): List<FuelRecord> =
        FuelRecordDao(helper.writableDatabase).getPage(page, pageSize)

    fun getFuelCount(): Int = FuelRecordDao(helper.writableDatabase).count()

    fun getFuel(id: Long): FuelRecord? = FuelRecordDao(helper.writableDatabase).getById(id)

    fun getMaintenancePage(page: Int, pageSize: Int): List<MaintenanceRecord> =
        MaintenanceRecordDao(helper.writableDatabase).getPage(page, pageSize)

    fun getMaintenanceCount(): Int = MaintenanceRecordDao(helper.writableDatabase).count()

    fun getMaintenance(id: Long): MaintenanceRecord? = MaintenanceRecordDao(helper.writableDatabase).getById(id)

    fun saveFuel(record: FuelRecord, addToCash: Boolean): Boolean {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val fuelDao = FuelRecordDao(db)
            val transactionDao = TransactionDao(db)
            val previous = if (record.id > 0) fuelDao.getById(record.id) else null
            val previousTransaction = previous?.transactionId?.let { transactionDao.getById(it) }
            if (previous == null && fuelDao.maxKm() >= record.currentKm) return false

            if (previous != null) undoStack.addLast(MaintenanceUndoAction.UpdatedFuel(previous, previousTransaction))

            val recordId = if (record.id == 0L) {
                fuelDao.insert(record)
            } else {
                fuelDao.update(record)
                record.id
            }
            val current = fuelDao.getById(recordId) ?: record.copy(id = recordId)
            val transactionId = syncFuelTransaction(current, addToCash)
            fuelDao.updateTransactionId(recordId, transactionId)
            recalculateFuelAverages(fuelDao)

            if (previous == null) undoStack.addLast(MaintenanceUndoAction.CreatedFuel(recordId, transactionId))
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun deleteFuel(recordId: Long, deleteLinkedCash: Boolean) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val fuelDao = FuelRecordDao(db)
            val transactionDao = TransactionDao(db)
            val previous = fuelDao.getById(recordId)
            if (previous != null) {
                val deletedTransaction = if (deleteLinkedCash) previous.transactionId?.let { transactionDao.getById(it) } else null
                if (deleteLinkedCash && previous.transactionId != null) transactionDao.delete(previous.transactionId)
                fuelDao.delete(recordId)
                recalculateFuelAverages(fuelDao)
                undoStack.addLast(MaintenanceUndoAction.DeletedFuel(previous, deletedTransaction))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun saveMaintenance(record: MaintenanceRecord, addToCash: Boolean) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val maintenanceDao = MaintenanceRecordDao(db)
            val transactionDao = TransactionDao(db)
            val previous = if (record.id > 0) maintenanceDao.getById(record.id) else null
            val previousTransaction = previous?.transactionId?.let { transactionDao.getById(it) }

            if (previous != null) undoStack.addLast(MaintenanceUndoAction.UpdatedMaintenance(previous, previousTransaction))

            val recordId = if (record.id == 0L) {
                maintenanceDao.insert(record)
            } else {
                maintenanceDao.update(record)
                record.id
            }
            val current = maintenanceDao.getById(recordId) ?: record.copy(id = recordId)
            val transactionId = syncMaintenanceTransaction(current, addToCash)
            maintenanceDao.updateTransactionId(recordId, transactionId)

            if (previous == null) undoStack.addLast(MaintenanceUndoAction.CreatedMaintenance(recordId, transactionId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteMaintenance(recordId: Long, deleteLinkedCash: Boolean) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val maintenanceDao = MaintenanceRecordDao(db)
            val transactionDao = TransactionDao(db)
            val previous = maintenanceDao.getById(recordId)
            if (previous != null) {
                val deletedTransaction = if (deleteLinkedCash) previous.transactionId?.let { transactionDao.getById(it) } else null
                if (deleteLinkedCash && previous.transactionId != null) transactionDao.delete(previous.transactionId)
                maintenanceDao.delete(recordId)
                undoStack.addLast(MaintenanceUndoAction.DeletedMaintenance(previous, deletedTransaction))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun undoLastAction(): Boolean {
        val action = undoStack.pollLast() ?: return false
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val fuelDao = FuelRecordDao(db)
            val maintenanceDao = MaintenanceRecordDao(db)
            val transactionDao = TransactionDao(db)
            when (action) {
                is MaintenanceUndoAction.CreatedFuel -> {
                    fuelDao.delete(action.recordId)
                    action.transactionId?.let { transactionDao.delete(it) }
                    recalculateFuelAverages(fuelDao)
                }
                is MaintenanceUndoAction.UpdatedFuel -> {
                    val current = fuelDao.getById(action.previous.id)
                    if (current?.transactionId != null && current.transactionId != action.previous.transactionId) {
                        transactionDao.delete(current.transactionId)
                    }
                    fuelDao.insert(action.previous)
                    action.previousTransaction?.let { transactionDao.insert(it) }
                    recalculateFuelAverages(fuelDao)
                }
                is MaintenanceUndoAction.DeletedFuel -> {
                    fuelDao.insert(action.previous)
                    action.deletedTransaction?.let { transactionDao.insert(it) }
                    recalculateFuelAverages(fuelDao)
                }
                is MaintenanceUndoAction.CreatedMaintenance -> {
                    maintenanceDao.delete(action.recordId)
                    action.transactionId?.let { transactionDao.delete(it) }
                }
                is MaintenanceUndoAction.UpdatedMaintenance -> {
                    val current = maintenanceDao.getById(action.previous.id)
                    if (current?.transactionId != null && current.transactionId != action.previous.transactionId) {
                        transactionDao.delete(current.transactionId)
                    }
                    maintenanceDao.insert(action.previous)
                    action.previousTransaction?.let { transactionDao.insert(it) }
                }
                is MaintenanceUndoAction.DeletedMaintenance -> {
                    maintenanceDao.insert(action.previous)
                    action.deletedTransaction?.let { transactionDao.insert(it) }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return true
    }

    private fun syncFuelTransaction(record: FuelRecord, addToCash: Boolean): Long? {
        val db = helper.writableDatabase
        val transactionDao = TransactionDao(db)
        if (!addToCash) {
            record.transactionId?.let { transactionDao.delete(it) }
            return null
        }
        return upsertExpense(
            existingId = record.transactionId,
            categoryName = "Gasolina",
            amountCents = record.totalCents,
            description = "Abastecimento ${record.currentKm} km",
            createdAtMillis = record.createdAtMillis,
        )
    }

    private fun syncMaintenanceTransaction(record: MaintenanceRecord, addToCash: Boolean): Long? {
        val db = helper.writableDatabase
        val transactionDao = TransactionDao(db)
        if (!addToCash) {
            record.transactionId?.let { transactionDao.delete(it) }
            return null
        }
        return upsertExpense(
            existingId = record.transactionId,
            categoryName = cashCategoryForMaintenance(record.type),
            amountCents = record.totalCents,
            description = "Manutencao: ${record.description.ifBlank { record.type }}",
            createdAtMillis = record.createdAtMillis,
        )
    }

    private fun upsertExpense(
        existingId: Long?,
        categoryName: String,
        amountCents: Long,
        description: String,
        createdAtMillis: Long,
    ): Long {
        val db = helper.writableDatabase
        val transactionDao = TransactionDao(db)
        val category = findExpenseCategory(categoryName)
        val transaction = TransactionEntity(
            id = existingId ?: 0L,
            type = TransactionType.EXPENSE,
            categoryId = category?.id,
            categoryName = category?.name ?: categoryName,
            amountCents = amountCents,
            description = description,
            createdAtMillis = createdAtMillis,
        )
        return if (existingId != null && transactionDao.getById(existingId) != null) {
            transactionDao.update(transaction)
            existingId
        } else {
            transactionDao.insert(transaction)
        }
    }

    private fun findExpenseCategory(name: String): CategoryEntity? =
        CategoryDao(helper.writableDatabase)
            .getByType(TransactionType.EXPENSE)
            .firstOrNull { it.name.equals(name, ignoreCase = true) }

    private fun cashCategoryForMaintenance(type: String): String =
        when (normalize(type)) {
            "oleo" -> "Oleo"
            "pneu", "pneu dianteiro", "pneu traseiro" -> "Pneu"
            "freio" -> "Freio"
            "outro" -> "Outro"
            else -> "Manutencao"
        }

    private fun recalculateFuelAverages(fuelDao: FuelRecordDao) {
        FuelConsumptionCalculator.recalculate(fuelDao.getAllAscending()).forEach { update ->
            fuelDao.updateCalculatedConsumption(
                recordId = update.recordId,
                average = update.averageKmPerLiter,
                costPerKmCents = update.costPerKmCents,
                calculatedDistanceKm = update.calculatedDistanceKm,
                litersUsedInCalculationMilli = update.litersUsedInCalculationMilli,
                previousFuelRecordId = update.previousFuelRecordId,
                isConsumptionCalculated = update.isConsumptionCalculated,
            )
        }
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace("ó", "o")
            .replace("ç", "c")
            .trim()

    private data class CareRule(val title: String, val storageName: String, val intervalKm: Long)

    private val careRules = listOf(
        CareRule("Oleo", "Oleo", 1_000L),
        CareRule("Freio", "Freio", 5_000L),
        CareRule("Relacao", "Relacao", 10_000L),
        CareRule("Pneu dianteiro", "Pneu dianteiro", 10_000L),
        CareRule("Pneu traseiro", "Pneu traseiro", 8_000L),
    )
}
