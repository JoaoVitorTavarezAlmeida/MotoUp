package com.example.motoup.model

data class AppNotification(
    val id: Long = 0,
    val title: String,
    val message: String,
    val type: AppNotificationType,
    val createdAtMillis: Long,
    val isRead: Boolean = false,
    val reference: String? = null,
)
