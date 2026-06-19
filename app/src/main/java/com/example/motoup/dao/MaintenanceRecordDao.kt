package com.example.motoup.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.DateRange
import com.example.motoup.model.MaintenanceRecord

class MaintenanceRecordDao(private val db: SQLiteDatabase) {
    fun insert(record: MaintenanceRecord): Long {
        val values = record.toContentValues(includeId = record.id > 0)
        return db.insertWithOnConflict("maintenance_records", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun update(record: MaintenanceRecord) {
        db.update("maintenance_records", record.toContentValues(includeId = false), "id = ?", arrayOf(record.id.toString()))
    }

    fun updateTransactionId(recordId: Long, transactionId: Long?) {
        val values = ContentValues().apply {
            if (transactionId == null) putNull("transaction_id") else put("transaction_id", transactionId)
        }
        db.update("maintenance_records", values, "id = ?", arrayOf(recordId.toString()))
    }

    fun delete(id: Long) {
        db.delete("maintenance_records", "id = ?", arrayOf(id.toString()))
    }

    fun getById(id: Long): MaintenanceRecord? {
        val cursor = db.rawQuery(
            """
            SELECT id, current_km, type, description, total_cents, note, created_at_millis, transaction_id
            FROM maintenance_records
            WHERE id = ?
            """.trimIndent(),
            arrayOf(id.toString()),
        )
        return cursor.use { if (it.moveToFirst()) it.toMaintenanceRecord() else null }
    }

    fun getPage(page: Int, pageSize: Int): List<MaintenanceRecord> {
        val offset = page.coerceAtLeast(0) * pageSize
        val cursor = db.rawQuery(
            """
            SELECT id, current_km, type, description, total_cents, note, created_at_millis, transaction_id
            FROM maintenance_records
            ORDER BY created_at_millis DESC, id DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(pageSize.toString(), offset.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toMaintenanceRecord())
            }
        }
    }

    fun getRecent(limit: Int): List<MaintenanceRecord> {
        val cursor = db.rawQuery(
            """
            SELECT id, current_km, type, description, total_cents, note, created_at_millis, transaction_id
            FROM maintenance_records
            ORDER BY created_at_millis DESC, id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toMaintenanceRecord())
            }
        }
    }

    fun getRecent(limit: Int, dateRange: DateRange): List<MaintenanceRecord> {
        val cursor = db.rawQuery(
            """
            SELECT id, current_km, type, description, total_cents, note, created_at_millis, transaction_id
            FROM maintenance_records
            WHERE created_at_millis >= ?
              AND created_at_millis < ?
            ORDER BY created_at_millis DESC, id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(dateRange.startMillis.toString(), dateRange.endMillis.toString(), limit.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toMaintenanceRecord())
            }
        }
    }

    fun count(): Int {
        val cursor = db.rawQuery("SELECT COUNT(*) FROM maintenance_records", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun totalCents(): Long {
        val cursor = db.rawQuery("SELECT COALESCE(SUM(total_cents), 0) FROM maintenance_records", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    fun totalCentsBetween(startMillis: Long, endMillis: Long): Long {
        val cursor = db.rawQuery(
            "SELECT COALESCE(SUM(total_cents), 0) FROM maintenance_records WHERE created_at_millis >= ? AND created_at_millis < ?",
            arrayOf(startMillis.toString(), endMillis.toString()),
        )
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    fun maxKm(): Long {
        val cursor = db.rawQuery("SELECT COALESCE(MAX(current_km), 0) FROM maintenance_records", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    fun latestByType(type: String): MaintenanceRecord? {
        val cursor = db.rawQuery(
            """
            SELECT id, current_km, type, description, total_cents, note, created_at_millis, transaction_id
            FROM maintenance_records
            WHERE lower(type) = lower(?)
            ORDER BY current_km DESC, created_at_millis DESC, id DESC
            LIMIT 1
            """.trimIndent(),
            arrayOf(type),
        )
        return cursor.use { if (it.moveToFirst()) it.toMaintenanceRecord() else null }
    }

    private fun MaintenanceRecord.toContentValues(includeId: Boolean): ContentValues =
        ContentValues().apply {
            if (includeId) put("id", id)
            put("current_km", currentKm)
            put("type", type)
            put("description", description)
            put("total_cents", totalCents)
            put("note", note)
            put("created_at_millis", createdAtMillis)
            if (transactionId == null) putNull("transaction_id") else put("transaction_id", transactionId)
        }

    private fun Cursor.toMaintenanceRecord(): MaintenanceRecord =
        MaintenanceRecord(
            id = getLong(0),
            currentKm = getLong(1),
            type = getString(2),
            description = getString(3),
            totalCents = getLong(4),
            note = getString(5),
            createdAtMillis = getLong(6),
            transactionId = if (isNull(7)) null else getLong(7),
        )
}
