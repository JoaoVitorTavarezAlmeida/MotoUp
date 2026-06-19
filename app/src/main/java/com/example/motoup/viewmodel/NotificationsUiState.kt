package com.example.motoup.viewmodel

import com.example.motoup.model.AppNotification

data class NotificationsUiState(
    val notifications: List<AppNotification> = emptyList(),
    val page: Int = 0,
    val totalItems: Int = 0,
    val unreadCount: Int = 0,
) {
    val pageCount: Int
        get() = if (totalItems == 0) 1 else ((totalItems - 1) / PAGE_SIZE) + 1

    companion object {
        const val PAGE_SIZE = 10
    }
}
