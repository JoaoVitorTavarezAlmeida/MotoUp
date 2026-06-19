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
import com.example.motoup.model.ReportPeriod
import com.example.motoup.ui.components.CompactInfoRow
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.MetricCard
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.components.TypeBadge
import com.example.motoup.ui.components.typeColor
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.theme.LocalMotoUpColors

@Composable
fun SummaryScreen(
    summary: CashSummary,
    categoryTotals: List<CategoryTotal>,
    reportPeriod: ReportPeriod,
    onReportPeriodChange: (ReportPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Resumo", "Totais gerais e por categoria")

        ReportPeriodSelector(
            period = reportPeriod,
            onPeriodChange = onReportPeriodChange,
            modifier = Modifier.fillMaxWidth(),
        )

        MetricCard(
            label = "Saldo",
            value = formatMoney(summary.balanceCents),
            accent = appColors.dailyGoal,
            containerColor = appColors.dailyGoalContainer,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard(
                label = "Entradas",
                value = formatMoney(summary.incomeCents),
                accent = appColors.income,
                containerColor = appColors.incomeContainer,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "Saídas",
                value = formatMoney(summary.expenseCents),
                accent = appColors.expense,
                containerColor = appColors.expenseContainer,
                modifier = Modifier.weight(1f),
            )
        }

        Text("Por categoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (categoryTotals.isEmpty()) {
                item { EmptyState("Nenhuma movimentação registrada.") }
            }
            items(categoryTotals) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
                    border = BorderStroke(1.dp, appColors.border),
                    shape = MaterialTheme.shapes.large,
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
        }
    }
}
