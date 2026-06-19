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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.motoup.model.CashSummary
import com.example.motoup.model.CategoryTotal
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.PeriodFilterType
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.CompactInfoRow
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.MetricCard
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.components.TypeBadge
import com.example.motoup.ui.components.typeColor
import com.example.motoup.ui.format.formatDate
import com.example.motoup.ui.format.formatDateTime
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.theme.LocalMotoUpColors

@Composable
fun SummaryScreen(
    summary: CashSummary,
    categoryTotals: List<CategoryTotal>,
    transactions: List<TransactionEntity>,
    reportPeriod: PeriodFilter,
    onReportPeriodChange: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    val hasData = summary.incomeCents != 0L ||
        summary.expenseCents != 0L ||
        categoryTotals.isNotEmpty() ||
        transactions.isNotEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenTitle("Resumo", "Totais gerais e por categoria")
        }

        item {
            ReportPeriodSelector(
                period = reportPeriod,
                onPeriodChange = onReportPeriodChange,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (reportPeriod.type == PeriodFilterType.CUSTOM) {
            item {
                Text(
                    "${formatDate(reportPeriod.startDate)} ate ${formatDate(reportPeriod.endDate)}",
                    color = appColors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appColors.dailyGoalContainer),
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saldo do periodo", color = appColors.textSecondary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatMoney(summary.balanceCents),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = appColors.dailyGoal,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    label = "Entradas",
                    value = formatMoney(summary.incomeCents),
                    accent = appColors.income,
                    containerColor = appColors.incomeContainer,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    label = "Saidas",
                    value = formatMoney(summary.expenseCents),
                    accent = appColors.expense,
                    containerColor = appColors.expenseContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (!hasData) {
            item { EmptyState("Nenhuma movimentacao encontrada nesse periodo.") }
        } else {
            item {
                Text("Por categoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(categoryTotals) { item ->
                CategorySummaryCard(item)
            }

            item {
                Text("Ultimas movimentacoes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(transactions.take(5), key = { it.id }) { transaction ->
                SummaryTransactionCard(transaction)
            }
        }
    }
}

@Composable
private fun CategorySummaryCard(item: CategoryTotal) {
    val appColors = LocalMotoUpColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
        border = BorderStroke(1.dp, appColors.border),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.categoryName, fontWeight = FontWeight.Bold)
                TypeBadge(item.type)
            }
            CompactInfoRow(
                label = "Total",
                value = formatMoney(item.totalCents),
                valueColor = typeColor(item.type),
            )
        }
    }
}

@Composable
private fun SummaryTransactionCard(transaction: TransactionEntity) {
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
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TypeBadge(transaction.type)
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
        }
    }
}
