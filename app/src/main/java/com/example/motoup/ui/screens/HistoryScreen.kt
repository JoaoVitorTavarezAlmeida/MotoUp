package com.example.motoup.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.motoup.model.ReportPeriod
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionSortOrder
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.MotoUpSelectableChip
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.components.TypeBadge
import com.example.motoup.ui.components.typeColor
import com.example.motoup.ui.format.formatDateTime
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.theme.LocalMotoUpColors

@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    page: Int,
    pageCount: Int,
    sortOrder: TransactionSortOrder,
    onSortChange: (TransactionSortOrder) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    reportPeriod: ReportPeriod,
    onReportPeriodChange: (ReportPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Histórico", "Movimentações registradas no caixa")

        ReportPeriodSelector(
            period = reportPeriod,
            onPeriodChange = onReportPeriodChange,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TransactionSortOrder.entries.forEach { order ->
                MotoUpSelectableChip(
                    text = order.label,
                    selected = sortOrder == order,
                    onClick = { onSortChange(order) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (transactions.isEmpty()) {
                item { EmptyState("Nenhuma movimentação registrada.") }
            }
            items(transactions, key = { it.id }) { transaction ->
                TransactionRow(transaction, onEdit, onDelete)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onPreviousPage, enabled = page > 0) {
                Text("Anterior")
            }
        Text("Página ${page + 1} de $pageCount", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onNextPage, enabled = page < pageCount - 1) {
                Text("Próxima")
            }
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: TransactionEntity,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val appColors = LocalMotoUpColors.current
    val sign = if (transaction.type == TransactionType.INCOME) "+" else "-"
    val color = typeColor(transaction.type)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
        border = BorderStroke(1.dp, appColors.border),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    TypeBadge(transaction.type)
                    if (transaction.type == TransactionType.INCOME && !transaction.countsForDailyGoal) {
                        Text(
                            "Nao conta para meta",
                            color = appColors.dailyGoal,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(transaction.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "$sign ${formatMoney(transaction.amountCents)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
            }

            Text(
                if (transaction.description.isBlank()) "Sem descricao" else transaction.description,
                color = if (transaction.description.isBlank()) appColors.textSecondary else appColors.textPrimary,
            )
            Text(formatDateTime(transaction.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = appColors.textSecondary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onEdit(transaction.id) }) {
                    Text("Editar")
                }
                TextButton(onClick = { onDelete(transaction.id) }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
