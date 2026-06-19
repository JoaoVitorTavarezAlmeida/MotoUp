package com.example.motoup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.motoup.R
import com.example.motoup.model.CashSummary
import com.example.motoup.model.DailyGoalSummary
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.MetricCard
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.theme.LocalMotoUpColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    summary: CashSummary,
    dailyGoal: DailyGoalSummary,
    unreadNotifications: Int,
    streetModeEnabled: Boolean,
    onNewTransaction: (TransactionType) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPreferences: () -> Unit,
    onToggleStreetMode: (Boolean) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    reportPeriod: PeriodFilter,
    onReportPeriodChange: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            ScreenTitle(
                title = "MotoUp",
                subtitle = "Caixa rápido para o dia de trabalho",
                modifier = Modifier.weight(1f),
            )
            Row {
                Box {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications_bell),
                            contentDescription = "Notificações",
                        )
                    }
                    if (unreadNotifications > 0) {
                        Card(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 2.dp),
                            colors = CardDefaults.cardColors(containerColor = appColors.expense),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onOpenPreferences) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Preferências",
                    )
                }
            }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportPeriodSelector(
                    period = reportPeriod,
                    onPeriodChange = onReportPeriodChange,
                    modifier = Modifier.weight(1f),
                    useContainer = false,
                )

                OutlinedButton(
                    onClick = { onToggleStreetMode(!streetModeEnabled) },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = if (streetModeEnabled) "Modo Rua: Ativo" else "Modo Rua: Inativo",
                        fontWeight = FontWeight.Bold,
                        color = if (streetModeEnabled) appColors.primary else appColors.textSecondary,
                    )
                }
            }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = appColors.dailyGoalContainer),
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo atual", color = appColors.textSecondary, style = MaterialTheme.typography.titleMedium)
                Text(
                    formatMoney(summary.balanceCents),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = appColors.dailyGoal,
                )
            }
        }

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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Meta diária", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val progress = if (dailyGoal.targetCents <= 0) 0f else (dailyGoal.countedIncomeCents.toFloat() / dailyGoal.targetCents).coerceIn(0f, 1f)
                    if (!dailyGoal.enabledToday) {
                        Text("Meta diária desativada", color = appColors.textSecondary)
                    } else {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = if (dailyGoal.isReached) appColors.income else appColors.dailyGoal,
                            trackColor = appColors.border,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (dailyGoal.isReached) "Meta batida" else "Faltam ${formatMoney(dailyGoal.remainingCents)}",
                                color = if (dailyGoal.isReached) appColors.income else appColors.dailyGoal,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("${(progress * 100).toInt()}%", color = appColors.textSecondary)
                        }
                    }
                    Text(
                        "Conta para meta: ${formatMoney(dailyGoal.countedIncomeCents)} de ${formatMoney(dailyGoal.targetCents)}",
                        color = appColors.textSecondary,
                    )
                    Text(
                        "Entradas totais hoje: ${formatMoney(dailyGoal.totalIncomeCents)}",
                        color = appColors.textSecondary,
                    )
                }

                Column(
                    modifier = Modifier.width(58.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FloatingActionButton(
                        onClick = { onNewTransaction(TransactionType.INCOME) },
                        modifier = Modifier.size(54.dp),
                        shape = CircleShape,
                        containerColor = appColors.income,
                        contentColor = Color(0xFF052E16),
                    ) {
                        Text("+", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    FloatingActionButton(
                        onClick = { onNewTransaction(TransactionType.EXPENSE) },
                        modifier = Modifier.size(54.dp),
                        shape = CircleShape,
                        containerColor = appColors.expense,
                        contentColor = Color.White,
                    ) {
                        Text("-", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

            Spacer(Modifier.height(8.dp))
        }
    }
}
