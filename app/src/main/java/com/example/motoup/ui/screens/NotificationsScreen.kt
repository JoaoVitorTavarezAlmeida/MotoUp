package com.example.motoup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.motoup.model.AppNotification
import com.example.motoup.model.AppNotificationType
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.formatDateTime
import com.example.motoup.ui.theme.LocalMotoUpColors
import com.example.motoup.viewmodel.NotificationsUiState

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBack: () -> Unit,
    onMarkAsRead: (Long) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onClearRead: () -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Tem certeza que deseja excluir?") },
            text = { Text("As notificações lidas serão removidas.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearRead()
                        showClearDialog = false
                    },
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Notificações", "Histórico de mensagens importantes")

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text("Voltar")
            }
            OutlinedButton(onClick = onMarkAllAsRead, enabled = state.unreadCount > 0, modifier = Modifier.weight(1f)) {
                Text("Marcar lidas")
            }
        }

        OutlinedButton(
            onClick = { showClearDialog = true },
            enabled = state.notifications.any { it.isRead },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Limpar lidas")
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.notifications.isEmpty()) {
                item { EmptyState("Nenhuma notificação registrada.") }
            }
            items(state.notifications, key = { it.id }) { notification ->
                NotificationRow(notification = notification, onMarkAsRead = onMarkAsRead)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onPreviousPage, enabled = state.page > 0) {
                Text("Anterior")
            }
            Text("Página ${state.page + 1} de ${state.pageCount}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onNextPage, enabled = state.page < state.pageCount - 1) {
                Text("Próxima")
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, onMarkAsRead: (Long) -> Unit) {
    val colors = LocalMotoUpColors.current
    val accent = notificationTypeColor(notification.type)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.cardSecondary),
        border = BorderStroke(1.dp, if (notification.isRead) colors.border else accent),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(notification.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(notification.type.label, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Text(notification.message, color = colors.textPrimary)
            notification.reference?.let {
                Text("Referência: $it", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(formatDateTime(notification.createdAtMillis), color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                if (notification.isRead) {
                    Text("Lida", color = colors.textSecondary, style = MaterialTheme.typography.labelLarge)
                } else {
                    TextButton(onClick = { onMarkAsRead(notification.id) }) {
                        Text("Marcar como lida")
                    }
                }
            }
        }
    }
}

@Composable
private fun notificationTypeColor(type: AppNotificationType) =
    when (type) {
        AppNotificationType.SUCCESS -> LocalMotoUpColors.current.income
        AppNotificationType.ERROR -> LocalMotoUpColors.current.expense
        AppNotificationType.WARNING,
        AppNotificationType.UNDO -> LocalMotoUpColors.current.dailyGoal
        AppNotificationType.INFO -> LocalMotoUpColors.current.primary
    }
