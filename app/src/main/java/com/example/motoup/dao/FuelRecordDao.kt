package com.example.motoup.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.DateRange
import com.example.motoup.model.FuelRecord

class FuelRecordDao(private val db: SQLiteDatabase) {
    fun insert(record: FuelRecord): Long {
        val values = record.toContentValues(includeId = record.id > 0)
        return db.insertWithOnConflict("fuel_records", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun update(record: FuelRecord) {
        db.update("fuel_records", record.toContentValues(includeId = false), "id = ?", arrayOf(record.id.toString()))
    }

    fun updateCalculatedConsumption(
        recordId: Long,
        average: Double?,
        costPerKmCents: Long?,
        calculatedDistanceKm: Long?,
        litersUsedInCalculationMilli: Long?,
        previousFuelRecordId: Long?,
        isConsumptionCalculated: Boolean,
    ) {
        val values = ContentValues().apply {
            if (average == null) putNull("average_km_per_liter") else put("average_km_per_liter", average)
            if (costPerKmCents == null) putNull("cost_per_km_cents") else put("cost_per_km_cents", costPerKmCents)
            if (calculatedDistanceKm == null) putNull("calculated_distance_km") else put("calculated_distance_km", calculatedDistanceKm)
            if (litersUsedInCalculationMilli == null) putNull("liters_used_in_calculation_milli") else put("liters_used_in_calculation_milli", litersUsedInCalculationMilli)
            if (previousFuelRecordId == null) putNull("previous_fuel_record_id") else put("previous_fuel_record_id", previousFuelRecordId)
            put("is_consumption_calculated", if (isConsumptionCalculated) 1 else 0)
        }
        db.update("fuel_records", values, "id = ?", arrayOf(recordId.toString()))
    }

    fun updateTransactionId(recordId: Long, transactionId: Long?) {
        val values = ContentValues().apply {
            if (transactionId == null) putNull("transaction_id") else put("transaction_id", transactionId)
        }
        db.update("fuel_records", values, "id = ?", arrayOf(recordId.toString()))
    }

    fun delete(id: Long) {
        db.delete("fuel_records", "id = ?", arrayOf(id.toString()))
    }

    fun getById(id: Long): FuelRecord? =
        queryOne("WHERE id = ?", arrayOf(id.toString()))

    fun getPage(page: Int, pageSize: Int): List<FuelRecord> {
        val offset = page.coerceAtLeast(0) * pageSize
        return queryList(
            orderAndLimit = "ORDER BY created_at_millis DESC, id DESC LIMIT ? OFFSET ?",
            args = arrayOf(pageSize.toString(), offset.toString()),
        )
    }

    fun getRecent(limit: Int): List<FuelRecord> =
        queryList(
            orderAndLimit = "ORDER BY created_at_millis DESC, id DESC LIMIT ?",
            args = arrayOf(limit.toString()),
        )

    fun getRecent(limit: Int, dateRange: DateRange): List<FuelRecord> =
        queryList(
            where = "WHERE created_at_millis >= ? AND created_at_millis < ?",
            orderAndLimit = "ORDER BY created_at_millis DESC, id DESC LIMIT ?",
            args = arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString(), limit.toString()),
        )

    fun getAllAscending(): List<FuelRecord> =
        queryList(orderAndLimit = "ORDER BY current_km ASC, created_at_millis ASC, id ASC", args = emptyArray())

    fun count(): Int {
        val cursor = db.rawQuery("SELECT COUNT(*) FROM fuel_records", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun totalCents(): Long =
        sum("SELECT COALESCE(SUM(total_cents), 0) FROM fuel_records", emptyArray())

    fun totalCentsBetween(startMillis: Long, endMillis: Long): Long =
        sum(
            "SELECT COALESCE(SUM(total_cents), 0) FROM fuel_records WHERE created_at_millis >= ? AND created_at_millis < ?",
            arrayOf(startMillis.toString(), endMillis.toString()),
        )

    fun latest(): FuelRecord? =
        queryOne("ORDER BY created_at_millis DESC, id DESC LIMIT 1", emptyArray())

    fun minKm(): Long =
        sum("SELECT COALESCE(MIN(current_km), 0) FROM fuel_records", emptyArray())

    fun maxKm(): Long =
        sum("SELECT COALESCE(MAX(current_km), 0) FROM fuel_records", emptyArray())

    fun latestAverage(): Double? {
        val cursor = db.rawQuery(
            """
            SELECT average_km_per_liter
            FROM fuel_records
            WHERE average_km_per_liter IS NOT NULL
            ORDER BY created_at_millis DESC, id DESC
            LIMIT 1
            """.trimIndent(),
            emptyArray(),
        )
        return cursor.use { if (it.moveToFirst()) it.getDouble(0) else null }
    }

    fun latestCostPerKmCents(): Long? {
        val cursor = db.rawQuery(
            """
            SELECT cost_per_km_cents
            FROM fuel_records
            WHERE cost_per_km_cents IS NOT NULL
            ORDER BY created_at_millis DESC, id DESC
            LIMIT 1
            """.trimIndent(),
            emptyArray(),
        )
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else null }
    }

    private fun queryOne(whereOrOrder: String, args: Array<String>): FuelRecord? {
        val cursor = db.rawQuery("${baseSelect()} $whereOrOrder", args)
        return cursor.use { if (it.moveToFirst()) it.toFuelRecord() else null }
    }

    private fun queryList(orderAndLimit: String, args: Array<String>): List<FuelRecord> {
        val cursor = db.rawQuery("${baseSelect()} $orderAndLimit", args)
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toFuelRecord())
            }
        }
    }

    private fun queryList(where: String, orderAndLimit: String, args: Array<String>): List<FuelRecord> {
        val cursor = db.rawQuery("${baseSelect()} $where $orderAndLimit", args)
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toFuelRecord())
            }
        }
    }

    private fun sum(sql: String, args: Array<String>): Long {
        val cursor = db.rawQuery(sql, args)
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    private fun baseSelect(): String =
        """
        SELECT id, current_km, liters_milli, total_cents, fuel_type, station, note,
               created_at_millis, average_km_per_liter, cost_per_km_cents,
               calculated_distance_km, liters_used_in_calculation_milli,
               previous_fuel_record_id, is_consumption_calculated, transaction_id
        FROM fuel_records
        """.trimIndent()

    private fun FuelRecord.toContentValues(includeId: Boolean): ContentValues =
        ContentValues().apply {
            if (includeId) put("id", id)
            put("current_km", currentKm)
            put("liters_milli", litersMilli)
            put("total_cents", totalCents)
            put("fuel_type", fuelType)
            put("station", station)
            put("note", note)
            put("created_at_millis", createdAtMillis)
            if (averageKmPerLiter == null) putNull("average_km_per_liter") else put("average_km_per_liter", averageKmPerLiter)
            if (costPerKmCents == null) putNull("cost_per_km_cents") else put("cost_per_km_cents", costPerKmCents)
            if (calculatedDistanceKm == null) putNull("calculated_distance_km") else put("calculated_distance_km", calculatedDistanceKm)
            if (litersUsedInCalculationMilli == null) putNull("liters_used_in_calculation_milli") else put("liters_used_in_calculation_milli", litersUsedInCalculationMilli)
            if (previousFuelRecordId == null) putNull("previous_fuel_record_id") else put("previous_fuel_record_id", previousFuelRecordId)
            put("is_consumption_calculated", if (isConsumptionCalculated) 1 else 0)
            if (transactionId == null) putNull("transaction_id") else put("transaction_id", transactionId)
        }

    private fun Cursor.toFuelRecord(): FuelRecord =
        FuelRecord(
            id = getLong(0),
            currentKm = getLong(1),
            litersMilli = getLong(2),
            totalCents = getLong(3),
            fuelType = getString(4),
            station = getString(5),
            note = getString(6),
            createdAtMillis = getLong(7),
            averageKmPerLiter = if (isNull(8)) null else getDouble(8),
            costPerKmCents = if (isNull(9)) null else getLong(9),
            calculatedDistanceKm = if (isNull(10)) null else getLong(10),
            litersUsedInCalculationMilli = if (isNull(11)) null else getLong(11),
            previousFuelRecordId = if (isNull(12)) null else getLong(12),
            isConsumptionCalculated = getInt(13) == 1,
            transactionId = if (isNull(14)) null else getLong(14),
        )
}
