package com.example.motoup.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.motoup.model.AppNotification
import com.example.motoup.model.AppNotificationType

class AppNotificationDao(private val db: SQLiteDatabase) {
    fun insert(notification: AppNotification): Long {
        val values = ContentValues().apply {
            if (notification.id > 0) put("id", notification.id)
            put("title", notification.title)
            put("message", notification.message)
            put("type", notification.type.name)
            put("created_at_millis", notification.createdAtMillis)
            put("is_read", if (notification.isRead) 1 else 0)
            if (notification.reference == null) putNull("reference") else put("reference", notification.reference)
        }
        return db.insertWithOnConflict("app_notifications", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getPage(page: Int, pageSize: Int): List<AppNotification> {
        val offset = page.coerceAtLeast(0) * pageSize
        val cursor = db.rawQuery(
            """
            SELECT id, title, message, type, created_at_millis, is_read, reference
            FROM app_notifications
            ORDER BY created_at_millis DESC, id DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(pageSize.toString(), offset.toString()),
        )
        return cursor.use {
            buildList {
                while (it.moveToNext()) add(it.toAppNotification())
            }
        }
    }

    fun count(): Int {
        val cursor = db.rawQuery("SELECT COUNT(*) FROM app_notifications", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun unreadCount(): Int {
        val cursor = db.rawQuery("SELECT COUNT(*) FROM app_notifications WHERE is_read = 0", emptyArray())
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun markAsRead(id: Long) {
        val values = ContentValues().apply { put("is_read", 1) }
        db.update("app_notifications", values, "id = ?", arrayOf(id.toString()))
    }

    fun markAllAsRead() {
        val values = ContentValues().apply { put("is_read", 1) }
        db.update("app_notifications", values, null, null)
    }

    fun deleteRead() {
        db.delete("app_notifications", "is_read = 1", emptyArray())
    }

    private fun Cursor.toAppNotification(): AppNotification =
        AppNotification(
            id = getLong(0),
            title = getString(1),
            message = getString(2),
            type = AppNotificationType.fromStorage(getString(3)),
            createdAtMillis = getLong(4),
            isRead = getInt(5) == 1,
            reference = if (isNull(6)) null else getString(6),
        )
}
