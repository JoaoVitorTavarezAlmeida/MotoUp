package com.example.motoup.repository

import android.content.Context
import com.example.motoup.dao.AppNotificationDao
import com.example.motoup.database.MotoUpDatabase
import com.example.motoup.model.AppNotification
import com.example.motoup.model.AppNotificationType

class AppNotificationRepository(context: Context) {
    private val helper = MotoUpDatabase(context.applicationContext)

    fun add(title: String, message: String, type: AppNotificationType, reference: String? = null) {
        AppNotificationDao(helper.writableDatabase).insert(
            AppNotification(
                title = title,
                message = message,
                type = type,
                createdAtMillis = System.currentTimeMillis(),
                reference = reference,
            )
        )
    }

    fun getPage(page: Int, pageSize: Int): List<AppNotification> =
        AppNotificationDao(helper.writableDatabase).getPage(page, pageSize)

    fun count(): Int = AppNotificationDao(helper.writableDatabase).count()

    fun unreadCount(): Int = AppNotificationDao(helper.writableDatabase).unreadCount()

    fun markAsRead(id: Long) {
        AppNotificationDao(helper.writableDatabase).markAsRead(id)
    }

    fun markAllAsRead() {
        AppNotificationDao(helper.writableDatabase).markAllAsRead()
    }

    fun deleteRead() {
        AppNotificationDao(helper.writableDatabase).deleteRead()
    }
}
