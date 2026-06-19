package com.example.motoup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.motoup.model.Commitment
import com.example.motoup.model.CommitmentPayment
import com.example.motoup.model.PlanningGoal
import com.example.motoup.model.PlanningMovement
import com.example.motoup.model.PlanningSummary
import com.example.motoup.ui.components.CompactInfoRow
import com.example.motoup.ui.components.MoneyInput
import com.example.motoup.ui.components.SaveCancelActions
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.formatDate
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.format.parseMoneyToCents
import com.example.motoup.ui.theme.LocalMotoUpColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val inputDateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).apply {
    isLenient = false
}

@Composable
fun PlanningScreen(
    state: PlanningSummary,
    onSaveGoal: (String, Long, String) -> Unit,
    onAddGoalMovement: (Long, String, Long) -> Unit,
    onSaveWeeklyGoal: (Long, Boolean) -> Unit,
    onSaveReserve: (Long) -> Unit,
    onAddReserveMovement: (Long, String, Long) -> Unit,
    onSaveCommitment: (Long?, String, Long, Int, Long, String, Boolean) -> Boolean,
    onDeleteCommitment: (Long) -> Unit,
    onPayCommitment: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf<PlanningMode>(PlanningMode.Overview) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var commitmentToPay by remember { mutableStateOf<Commitment?>(null) }
    var commitmentToDelete by remember { mutableStateOf<Commitment?>(null) }

    BackHandler(enabled = mode !is PlanningMode.Overview) {
        if (mode.isForm) showDiscardDialog = true else mode = PlanningMode.Overview
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar alteracoes?") },
            text = { Text("Os dados digitados ainda nao foram salvos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        mode = PlanningMode.Overview
                    },
                ) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Cancelar") }
            },
        )
    }

    commitmentToPay?.let { commitment ->
        AlertDialog(
            onDismissRequest = { commitmentToPay = null },
            title = { Text("Confirmar pagamento?") },
            text = {
                Text("${commitment.name} - parcela ${commitment.paidInstallments + 1}/${commitment.totalInstallments}")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPayCommitment(commitment.id)
                        commitmentToPay = null
                    },
                ) { Text("Pagar") }
            },
            dismissButton = {
                TextButton(onClick = { commitmentToPay = null }) { Text("Cancelar") }
            },
        )
    }

    commitmentToDelete?.let { commitment ->
        AlertDialog(
            onDismissRequest = { commitmentToDelete = null },
            title = { Text("Tem certeza que deseja excluir?") },
            text = { Text("O compromisso e o historico de parcelas dele serao removidos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCommitment(commitment.id)
                        commitmentToDelete = null
                    },
                ) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { commitmentToDelete = null }) { Text("Cancelar") }
            },
        )
    }

    val contentModifier = modifier
        .fillMaxSize()
        .padding(16.dp)

    when (val activeMode = mode) {
            PlanningMode.Overview -> PlanningOverview(
                state = state,
                onCommitments = { mode = PlanningMode.Commitments },
                onGoals = { mode = PlanningMode.Goals },
                onReserve = { mode = PlanningMode.Reserve },
                onHistory = { mode = PlanningMode.History },
                onSettings = { mode = PlanningMode.Settings },
                modifier = contentModifier,
            )

            PlanningMode.Commitments -> CommitmentsDetail(
                state = state,
                onBack = { mode = PlanningMode.Overview },
                onNewCommitment = { mode = PlanningMode.CommitmentForm(null) },
                onEditCommitment = { mode = PlanningMode.CommitmentForm(it) },
                onDeleteCommitment = { commitmentToDelete = it },
                onPayCommitment = { commitmentToPay = it },
                modifier = contentModifier,
            )

            PlanningMode.Goals -> GoalsDetail(
                state = state,
                onBack = { mode = PlanningMode.Overview },
                onGoalConfig = { mode = PlanningMode.GoalForm },
                onGoalAdd = { mode = PlanningMode.GoalMovementForm(isAddition = true) },
                onGoalRemove = { mode = PlanningMode.GoalMovementForm(isAddition = false) },
                modifier = contentModifier,
            )

            PlanningMode.Reserve -> ReserveDetail(
                state = state,
                onBack = { mode = PlanningMode.Overview },
                onReserveConfig = { mode = PlanningMode.ReserveForm },
                onReserveAdd = { mode = PlanningMode.ReserveMovementForm(isAddition = true) },
                onReserveRemove = { mode = PlanningMode.ReserveMovementForm(isAddition = false) },
                modifier = contentModifier,
            )

            PlanningMode.History -> PlanningHistoryDetail(
                state = state,
                onBack = { mode = PlanningMode.Overview },
                modifier = contentModifier,
            )

            PlanningMode.Settings -> PlanningSettingsDetail(
                state = state,
                onBack = { mode = PlanningMode.Overview },
                onWeeklyGoal = { mode = PlanningMode.WeeklyForm },
                modifier = contentModifier,
            )

            PlanningMode.GoalForm -> GoalForm(
                goal = state.goal,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { name, target, note ->
                    onSaveGoal(name, target, note)
                    mode = PlanningMode.Overview
                },
                modifier = contentModifier,
            )

            is PlanningMode.GoalMovementForm -> MovementForm(
                title = if (activeMode.isAddition) "Adicionar progresso" else "Remover progresso",
                isAddition = activeMode.isAddition,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { value, description, date ->
                    onAddGoalMovement(if (activeMode.isAddition) value else -value, description, date)
                    mode = PlanningMode.Overview
                },
                modifier = contentModifier,
            )

            PlanningMode.WeeklyForm -> WeeklyGoalForm(
                weeklyGoal = state.weeklyGoal,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { target, onlyDailyGoalEntries ->
                    onSaveWeeklyGoal(target, onlyDailyGoalEntries)
                    mode = PlanningMode.Overview
                },
                modifier = contentModifier,
            )

            PlanningMode.ReserveForm -> ReserveForm(
                targetCents = state.reserveGoal.targetCents,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { target ->
                    onSaveReserve(target)
                    mode = PlanningMode.Overview
                },
                modifier = contentModifier,
            )

            is PlanningMode.ReserveMovementForm -> MovementForm(
                title = if (activeMode.isAddition) "Adicionar a reserva" else "Retirar da reserva",
                isAddition = activeMode.isAddition,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { value, description, date ->
                    onAddReserveMovement(if (activeMode.isAddition) value else -value, description, date)
                    mode = PlanningMode.Overview
                },
                modifier = contentModifier,
            )

            is PlanningMode.CommitmentForm -> CommitmentForm(
                commitment = activeMode.commitment,
                onCancel = { mode = PlanningMode.Overview },
                onSave = { name, value, installments, dueDate, note, createCashExpense ->
                    if (onSaveCommitment(activeMode.commitment?.id, name, value, installments, dueDate, note, createCashExpense)) {
                        mode = PlanningMode.Overview
                        true
                    } else {
                        false
                    }
                },
                modifier = contentModifier,
            )
    }
}

@Composable
private fun PlanningOverview(
    state: PlanningSummary,
    onCommitments: () -> Unit,
    onGoals: () -> Unit,
    onReserve: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenTitle("Planejamento", "Metas simples para transformar o caixa em objetivo") }
        item { PlanningSummaryCard(state) }
        item {
            PlanningCard {
                Text("Acessos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                PlanningShortcutButton("Contas e parcelas", onCommitments)
                PlanningShortcutButton("Objetivos", onGoals)
                PlanningShortcutButton("Reserva", onReserve)
                PlanningShortcutButton("Historico de planejamento", onHistory)
                PlanningShortcutButton("Configuracoes do planejamento", onSettings)
            }
        }
        item { ProjectionCard(state) }
    }
}

@Composable
private fun CommitmentsDetail(
    state: PlanningSummary,
    onBack: () -> Unit,
    onNewCommitment: () -> Unit,
    onEditCommitment: (Commitment) -> Unit,
    onDeleteCommitment: (Commitment) -> Unit,
    onPayCommitment: (Commitment) -> Unit,
    modifier: Modifier = Modifier,
) {
    PlanningDetailScaffold("Contas e parcelas", onBack, modifier) {
        item {
            CommitmentsCard(
                commitments = state.commitments,
                paymentsByCommitment = state.commitmentPayments,
                onNew = onNewCommitment,
                onEdit = onEditCommitment,
                onDelete = onDeleteCommitment,
                onPay = onPayCommitment,
            )
        }
    }
}

@Composable
private fun GoalsDetail(
    state: PlanningSummary,
    onBack: () -> Unit,
    onGoalConfig: () -> Unit,
    onGoalAdd: () -> Unit,
    onGoalRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlanningDetailScaffold("Objetivos", onBack, modifier) {
        item { GoalCard(state.goal, state.goalMovements, onGoalConfig, onGoalAdd, onGoalRemove) }
    }
}

@Composable
private fun ReserveDetail(
    state: PlanningSummary,
    onBack: () -> Unit,
    onReserveConfig: () -> Unit,
    onReserveAdd: () -> Unit,
    onReserveRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlanningDetailScaffold("Reserva", onBack, modifier) {
        item { ReserveCard(state, state.reserveMovements, onReserveConfig, onReserveAdd, onReserveRemove) }
    }
}

@Composable
private fun PlanningHistoryDetail(
    state: PlanningSummary,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allMovements = (state.goalMovements + state.reserveMovements).sortedByDescending { it.createdAtMillis }
    val payments = state.commitmentPayments.values.flatten().sortedByDescending { it.paidAtMillis }
    PlanningDetailScaffold("Historico de planejamento", onBack, modifier) {
        if (allMovements.isEmpty() && payments.isEmpty()) {
            item {
                PlanningCard {
                    Text("Nenhuma acao de planejamento registrada.", color = LocalMotoUpColors.current.textSecondary)
                }
            }
        } else {
            if (allMovements.isNotEmpty()) {
                item {
                    PlanningCard {
                        Text("Movimentacoes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        allMovements.forEach { movement ->
                            val prefix = if (movement.amountCents >= 0L) "+" else "-"
                            CompactInfoRow(
                                "$prefix ${formatMoney(kotlin.math.abs(movement.amountCents))}",
                                "${movement.description.ifBlank { "Movimento" }} - ${formatDate(movement.createdAtMillis)}",
                            )
                        }
                    }
                }
            }
            if (payments.isNotEmpty()) {
                item {
                    PlanningCard {
                        Text("Pagamentos marcados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        payments.forEach { payment ->
                            CompactInfoRow(formatDate(payment.paidAtMillis), "Parcela ${payment.installmentNumber} paga")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanningSettingsDetail(
    state: PlanningSummary,
    onBack: () -> Unit,
    onWeeklyGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlanningDetailScaffold("Configuracoes", onBack, modifier) {
        item { WeeklyCard(state, onWeeklyGoal) }
    }
}

@Composable
private fun GoalCard(
    goal: PlanningGoal?,
    movements: List<PlanningMovement>,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
) {
    PlanningCard {
        SectionHeader("Objetivo atual", if (goal == null) "Novo objetivo" else "Editar meta", onEdit)
        if (goal == null) {
            Text("Defina um objetivo financeiro para acompanhar o avanco.", color = LocalMotoUpColors.current.textSecondary)
        } else {
            Text(
                "O valor atual e atualizado pelos botoes Adicionar progresso e Remover progresso.",
                color = LocalMotoUpColors.current.textSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(goal.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            ProgressBlock(current = goal.currentCents, target = goal.targetCents)
            CompactInfoRow("Faltam", formatMoney((goal.targetCents - goal.currentCents).coerceAtLeast(0L)), LocalMotoUpColors.current.dailyGoal)
            if (goal.note.isNotBlank()) Text(goal.note, color = LocalMotoUpColors.current.textSecondary)
            ActionRow(onAdd, onRemove, "Adicionar progresso", "Remover progresso")
            MovementHistory(movements)
        }
    }
}

@Composable
private fun WeeklyCard(state: PlanningSummary, onEdit: () -> Unit) {
    PlanningCard {
        SectionHeader("Meta semanal", if (state.weeklyGoal.targetCents <= 0L) "Configurar" else "Editar", onEdit)
        Text(
            "Calculado automaticamente com as entradas registradas nesta semana.",
            color = LocalMotoUpColors.current.textSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
        ProgressBlock(current = state.weeklyIncomeCents, target = state.weeklyGoal.targetCents)
        CompactInfoRow("Acumulado na semana", formatMoney(state.weeklyIncomeCents))
        CompactInfoRow("Faltam", formatMoney((state.weeklyGoal.targetCents - state.weeklyIncomeCents).coerceAtLeast(0L)), LocalMotoUpColors.current.dailyGoal)
    }
}

@Composable
private fun ReserveCard(
    state: PlanningSummary,
    movements: List<PlanningMovement>,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
) {
    PlanningCard {
        SectionHeader("Reserva", if (state.reserveGoal.targetCents <= 0L) "Configurar" else "Editar meta", onEdit)
        Text(
            "O valor atual e atualizado pelos botoes Adicionar a reserva e Retirar da reserva.",
            color = LocalMotoUpColors.current.textSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
        ProgressBlock(current = state.reserveGoal.currentCents, target = state.reserveGoal.targetCents)
        CompactInfoRow("Atual", formatMoney(state.reserveGoal.currentCents))
        CompactInfoRow("Faltam", formatMoney((state.reserveGoal.targetCents - state.reserveGoal.currentCents).coerceAtLeast(0L)), LocalMotoUpColors.current.dailyGoal)
        ActionRow(onAdd, onRemove, "Adicionar a reserva", "Retirar da reserva")
        MovementHistory(movements)
    }
}

@Composable
private fun CommitmentsCard(
    commitments: List<Commitment>,
    paymentsByCommitment: Map<Long, List<CommitmentPayment>>,
    onNew: () -> Unit,
    onEdit: (Commitment) -> Unit,
    onDelete: (Commitment) -> Unit,
    onPay: (Commitment) -> Unit,
) {
    PlanningCard {
        SectionHeader("Compromissos", "Novo compromisso", onNew)
        if (commitments.isEmpty()) {
            Text("Nenhum compromisso cadastrado.", color = LocalMotoUpColors.current.textSecondary)
        } else {
            commitments.forEach { commitment ->
                CommitmentItem(
                    commitment = commitment,
                    payments = paymentsByCommitment[commitment.id].orEmpty(),
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onPay = onPay,
                )
            }
        }
    }
}

@Composable
private fun CommitmentItem(
    commitment: Commitment,
    payments: List<CommitmentPayment>,
    onEdit: (Commitment) -> Unit,
    onDelete: (Commitment) -> Unit,
    onPay: (Commitment) -> Unit,
) {
    val paid = commitment.paidInstallments.coerceIn(0, commitment.totalInstallments)
    val remaining = (commitment.totalInstallments - paid).coerceAtLeast(0)
    val nextInstallment = (paid + 1).coerceAtMost(commitment.totalInstallments)
    val nextDueDate = addMonths(commitment.firstDueMillis, paid)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(commitment.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        CompactInfoRow("Parcela atual", if (remaining == 0) "Concluido" else "$nextInstallment/${commitment.totalInstallments}")
        CompactInfoRow("Proximo vencimento", if (remaining == 0) "Quitado" else formatDate(nextDueDate))
        CompactInfoRow("Valor", formatMoney(commitment.installmentCents))
        CompactInfoRow("Restam", "$remaining parcelas")
        ProgressBlock(current = paid.toLong(), target = commitment.totalInstallments.toLong())
        if (commitment.note.isNotBlank()) Text(commitment.note, color = LocalMotoUpColors.current.textSecondary)
        Button(
            onClick = { onPay(commitment) },
            enabled = remaining > 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (remaining > 0) "Pagar parcela" else "Compromisso quitado")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onEdit(commitment) }, modifier = Modifier.weight(1f)) {
                Text("Editar")
            }
            OutlinedButton(onClick = { onDelete(commitment) }, modifier = Modifier.weight(1f)) {
                Text("Excluir", color = MaterialTheme.colorScheme.error)
            }
        }
        CommitmentHistory(payments)
        Surface(color = LocalMotoUpColors.current.border, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
    }
}

@Composable
private fun ProjectionCard(state: PlanningSummary) {
    PlanningCard {
        Text("Projecao simples", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Estimativa baseada na sua media diaria de entradas.",
            color = LocalMotoUpColors.current.textSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
        CompactInfoRow("Falta no objetivo", formatMoney(state.projection.remainingCents))
        CompactInfoRow("Media diaria", formatMoney(state.projection.averageDailyCents))
        val estimate = state.projection.estimatedDays
        Text(
            text = when (estimate) {
                null -> "Registre entradas para estimar uma data."
                0L -> "Objetivo concluido."
                else -> "Estimativa: $estimate dias"
            },
            color = LocalMotoUpColors.current.textSecondary,
        )
    }
}

@Composable
private fun PlanningSummaryCard(state: PlanningSummary) {
    val monthPending = state.commitments.count { it.remainingInstallments > 0 && isCurrentMonth(addMonths(it.firstDueMillis, it.paidInstallments)) }
    val totalPlanned = state.commitments.sumOf { it.installmentCents * it.totalInstallments }
    val totalPaid = state.commitments.sumOf { it.installmentCents * it.paidInstallments.coerceAtMost(it.totalInstallments) }
    val remaining = (totalPlanned - totalPaid).coerceAtLeast(0L)

    PlanningCard {
        Text("Resumo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        CompactInfoRow("Contas pendentes do mes", monthPending.toString(), LocalMotoUpColors.current.dailyGoal)
        CompactInfoRow("Total previsto", formatMoney(totalPlanned))
        CompactInfoRow("Total pago", formatMoney(totalPaid), LocalMotoUpColors.current.income)
        CompactInfoRow("Falta pagar", formatMoney(remaining), LocalMotoUpColors.current.expense)
    }
}

@Composable
private fun PlanningShortcutButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PlanningDetailScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("Voltar") }
            }
        }
        content()
    }
}

@Composable
private fun GoalForm(goal: PlanningGoal?, onCancel: () -> Unit, onSave: (String, Long, String) -> Unit, modifier: Modifier = Modifier) {
    var name by remember(goal?.id) { mutableStateOf(goal?.name.orEmpty()) }
    var target by remember(goal?.id) { mutableStateOf(formatInput(goal?.targetCents ?: 0L)) }
    var note by remember(goal?.id) { mutableStateOf(goal?.note.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    FormScaffold(modifier) {
        Text("Objetivo atual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            name,
            { name = it },
            label = { Text("Nome do objetivo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        MoneyField(target, { target = it }, "Valor alvo")
        OutlinedTextField(
            note,
            { note = it },
            label = { Text("Observacao opcional") },
            minLines = 2,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelButtons(
            onSave = {
                val targetCents = parseMoneyToCents(target)
                if (name.isBlank()) error = "Informe o nome do objetivo."
                else if (targetCents == null) error = "Informe um valor alvo valido."
                else onSave(name, targetCents, note)
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun WeeklyGoalForm(weeklyGoal: com.example.motoup.model.WeeklyGoal, onCancel: () -> Unit, onSave: (Long, Boolean) -> Unit, modifier: Modifier = Modifier) {
    var value by remember(weeklyGoal.targetCents) { mutableStateOf(formatInput(weeklyGoal.targetCents)) }
    var onlyDailyGoalEntries by remember(weeklyGoal.onlyDailyGoalEntries) { mutableStateOf(weeklyGoal.onlyDailyGoalEntries) }
    var error by remember { mutableStateOf<String?>(null) }
    FormScaffold(modifier) {
        Text("Meta semanal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        MoneyField(value, { value = it }, "Valor alvo semanal")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = onlyDailyGoalEntries, onCheckedChange = { onlyDailyGoalEntries = it })
            Text("Considerar apenas entradas que contam para meta diaria")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelButtons(
            onSave = {
                val cents = parseMoneyToCents(value)
                if (cents == null) error = "Informe uma meta semanal valida." else onSave(cents, onlyDailyGoalEntries)
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun ReserveForm(targetCents: Long, onCancel: () -> Unit, onSave: (Long) -> Unit, modifier: Modifier = Modifier) {
    var target by remember(targetCents) { mutableStateOf(formatInput(targetCents)) }
    var error by remember { mutableStateOf<String?>(null) }
    FormScaffold(modifier) {
        Text("Reserva", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        MoneyField(target, { target = it }, "Meta da reserva")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelButtons(
            onSave = {
                val targetValue = parseMoneyToCents(target)
                if (targetValue == null) error = "Informe uma meta de reserva valida." else onSave(targetValue)
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun MovementForm(title: String, isAddition: Boolean, onCancel: () -> Unit, onSave: (Long, String, Long) -> Unit, modifier: Modifier = Modifier) {
    var value by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(formatDate(Calendar.getInstance().timeInMillis)) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    FormScaffold(modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        MoneyField(value, { value = it }, "Valor")
        OutlinedTextField(
            description,
            { description = it },
            label = { Text("Descricao") },
            minLines = 2,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            date,
            { date = it },
            label = { Text("Data (dd/mm/aaaa)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelButtons(
            onSave = {
                val cents = parseMoneyToCents(value)
                val parsedDate = parseDate(date)
                if (cents == null || cents <= 0L) error = "Informe um valor valido."
                else if (parsedDate == null) error = "Informe uma data valida no formato dd/mm/aaaa."
                else onSave(cents, description.ifBlank { if (isAddition) "Adicionado" else "Removido" }, parsedDate)
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun CommitmentForm(
    commitment: Commitment?,
    onCancel: () -> Unit,
    onSave: (String, Long, Int, Long, String, Boolean) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var name by remember(commitment?.id) { mutableStateOf(commitment?.name.orEmpty()) }
    var value by remember(commitment?.id) { mutableStateOf(formatInput(commitment?.installmentCents ?: 0L)) }
    var installments by remember(commitment?.id) { mutableStateOf(commitment?.totalInstallments?.toString().orEmpty()) }
    var firstDue by remember(commitment?.id) { mutableStateOf(commitment?.firstDueMillis?.let { formatDate(it) } ?: formatDate(Calendar.getInstance().timeInMillis)) }
    var note by remember(commitment?.id) { mutableStateOf(commitment?.note.orEmpty()) }
    var createCashExpense by remember(commitment?.id) { mutableStateOf(commitment?.createCashExpense ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    FormScaffold(modifier) {
        Text(if (commitment == null) "Novo compromisso" else "Editar compromisso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            name,
            { name = it },
            label = { Text("Nome") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        MoneyField(value, { value = it }, "Valor da parcela")
        OutlinedTextField(
            installments,
            { installments = it.filter(Char::isDigit) },
            label = { Text("Quantidade de parcelas") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            firstDue,
            { firstDue = it },
            label = { Text("Primeiro vencimento (dd/mm/aaaa)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            note,
            { note = it },
            label = { Text("Observacao opcional") },
            minLines = 2,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = createCashExpense, onCheckedChange = { createCashExpense = it })
            Text("Criar saida financeira automaticamente")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelButtons(
            onSave = {
                val cents = parseMoneyToCents(value)
                val count = installments.toIntOrNull()
                val due = parseDate(firstDue)
                if (name.isBlank()) error = "Informe o nome do compromisso."
                else if (cents == null || cents <= 0L) error = "Informe um valor valido."
                else if (count == null || count <= 0) error = "Informe a quantidade de parcelas."
                else if (commitment != null && count < commitment.paidInstallments) error = "Nao e possivel informar menos parcelas do que ja foi pago."
                else if (due == null) error = "Informe uma data valida no formato dd/mm/aaaa."
                else if (!onSave(name, cents, count, due, note, createCashExpense)) error = "Nao foi possivel salvar este compromisso."
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun MovementHistory(movements: List<PlanningMovement>) {
    if (movements.isEmpty()) return
    Text("Historico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    movements.take(5).forEach { movement ->
        val prefix = if (movement.amountCents >= 0L) "+" else "-"
        CompactInfoRow(
            "$prefix ${formatMoney(kotlin.math.abs(movement.amountCents))}",
            "${movement.description.ifBlank { "Movimento" }} - ${formatDate(movement.createdAtMillis)}",
        )
    }
}

@Composable
private fun CommitmentHistory(payments: List<CommitmentPayment>) {
    if (payments.isEmpty()) return
    Text("Historico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    payments.take(3).forEach { payment ->
        CompactInfoRow(
            formatDate(payment.paidAtMillis),
            "Parcela ${payment.installmentNumber} paga",
        )
    }
}

@Composable
private fun ActionRow(onPositive: () -> Unit, onNegative: () -> Unit, positiveText: String, negativeText: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPositive, modifier = Modifier.fillMaxWidth()) { Text(positiveText) }
        OutlinedButton(onClick = onNegative, modifier = Modifier.fillMaxWidth()) { Text(negativeText) }
    }
}

@Composable
private fun ProgressBlock(current: Long, target: Long) {
    val colors = LocalMotoUpColors.current
    val progress = if (target <= 0L) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
    CompactInfoRow("Avanco", "${formatMoney(current)} / ${formatMoney(target)}")
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
        color = colors.dailyGoal,
        trackColor = colors.border,
    )
    Text("${(progress * 100).toInt()}% concluido", color = colors.textSecondary)
}

@Composable
private fun PlanningCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalMotoUpColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.cardSecondary),
        border = BorderStroke(1.dp, colors.border),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun FormScaffold(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PlanningCard(content) }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun MoneyField(value: String, onValueChange: (String) -> Unit, label: String) {
    MoneyInput(value = value, onValueChange = onValueChange, label = label)
}

@Composable
private fun SaveCancelButtons(onSave: () -> Unit, onCancel: () -> Unit) {
    SaveCancelActions(onSave = onSave, onCancel = onCancel)
}

private fun parseDate(value: String): Long? =
    runCatching { inputDateFormatter.parse(value)?.time }.getOrNull()

private fun addMonths(startMillis: Long, months: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = startMillis
        add(Calendar.MONTH, months)
    }.timeInMillis

private val Commitment.remainingInstallments: Int
    get() = (totalInstallments - paidInstallments.coerceAtMost(totalInstallments)).coerceAtLeast(0)

private fun isCurrentMonth(millis: Long): Boolean {
    val now = Calendar.getInstance()
    val date = Calendar.getInstance().apply { timeInMillis = millis }
    return now.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
        now.get(Calendar.MONTH) == date.get(Calendar.MONTH)
}

private fun formatInput(cents: Long): String =
    if (cents <= 0L) "" else "%.2f".format(Locale.US, cents / 100.0)

private sealed interface PlanningMode {
    data object Overview : PlanningMode
    data object Commitments : PlanningMode
    data object Goals : PlanningMode
    data object Reserve : PlanningMode
    data object History : PlanningMode
    data object Settings : PlanningMode
    data object GoalForm : PlanningMode
    data class GoalMovementForm(val isAddition: Boolean) : PlanningMode
    data object WeeklyForm : PlanningMode
    data object ReserveForm : PlanningMode
    data class ReserveMovementForm(val isAddition: Boolean) : PlanningMode
    data class CommitmentForm(val commitment: Commitment?) : PlanningMode
}

private val PlanningMode.isForm: Boolean
    get() = this is PlanningMode.GoalForm ||
        this is PlanningMode.GoalMovementForm ||
        this is PlanningMode.WeeklyForm ||
        this is PlanningMode.ReserveForm ||
        this is PlanningMode.ReserveMovementForm ||
        this is PlanningMode.CommitmentForm
