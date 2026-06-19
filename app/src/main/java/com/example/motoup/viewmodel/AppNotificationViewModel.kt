package com.example.motoup.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.motoup.model.AppNotificationType
import com.example.motoup.repository.AppNotificationRepository

class AppNotificationViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppNotificationRepository(application)

    var uiState by mutableStateOf(NotificationsUiState())
        private set

    init {
        refresh()
    }

    fun refresh() {
        val count = repository.count()
        val page = uiState.page.coerceIn(0, ((count - 1).coerceAtLeast(0) / NotificationsUiState.PAGE_SIZE))
        uiState = uiState.copy(
            notifications = repository.getPage(page, NotificationsUiState.PAGE_SIZE),
            page = page,
            totalItems = count,
            unreadCount = repository.unreadCount(),
        )
    }

    fun add(title: String, message: String, type: AppNotificationType, reference: String? = null) {
        repository.add(title, message, type, reference)
        refresh()
    }

    fun markAsRead(id: Long) {
        repository.markAsRead(id)
        refresh()
    }

    fun markAllAsRead() {
        repository.markAllAsRead()
        refresh()
    }

    fun deleteRead() {
        repository.deleteRead()
        refresh()
    }

    fun nextPage() {
        if (uiState.page < uiState.pageCount - 1) {
            uiState = uiState.copy(page = uiState.page + 1)
            refresh()
        }
    }

    fun previousPage() {
        if (uiState.page > 0) {
            uiState = uiState.copy(page = uiState.page - 1)
            refresh()
        }
    }
}
