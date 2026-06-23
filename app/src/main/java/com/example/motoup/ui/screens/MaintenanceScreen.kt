package com.example.motoup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.motoup.model.FuelRecord
import com.example.motoup.model.MaintenanceCare
import com.example.motoup.model.MaintenanceHistoryItem
import com.example.motoup.model.MaintenanceRecord
import com.example.motoup.model.MotorcycleSummary
import com.example.motoup.model.PeriodFilter
import com.example.motoup.ui.components.CompactInfoRow
import com.example.motoup.ui.components.EditDeleteActions
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.MetricCard
import com.example.motoup.ui.components.MoneyInput
import com.example.motoup.ui.components.MotoUpCard
import com.example.motoup.ui.components.MotoUpSelectableChip
import com.example.motoup.ui.components.NumberInput
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.SaveCancelActions
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.formatAverageKmPerLiter
import com.example.motoup.ui.format.formatDate
import com.example.motoup.ui.format.formatDateTime
import com.example.motoup.ui.format.formatLiters
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.format.parseDecimalToMilli
import com.example.motoup.ui.format.parseMoneyToCents
import com.example.motoup.ui.theme.LocalMotoUpColors
import com.example.motoup.viewmodel.MaintenanceUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val maintenanceTypes = listOf(
    "Oleo",
    "Pneu dianteiro",
    "Pneu traseiro",
    "Relacao",
    "Freio",
    "Embreagem",
    "Lampada",
    "Cabo",
    "Revisao",
    "Outro",
)

private val maintenanceDateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).apply {
    isLenient = false
}

@Composable
fun MaintenanceScreen(
    state: MaintenanceUiState,
    onSaveFuel: (Long?, Long, Long, Long, String, String, String, Long?, Boolean) -> Boolean,
    onSaveMaintenance: (Long?, Long, String, String, Long, String, Long?, Boolean) -> Unit,
    onDeleteFuel: (Long, Boolean) -> Unit,
    onDeleteMaintenance: (Long, Boolean) -> Unit,
    onShowUndo: (String) -> Unit,
    reportPeriod: PeriodFilter,
    onReportPeriodChange: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf<MaintenanceMode>(MaintenanceMode.Overview) }
    var deleteTarget by remember { mutableStateOf<DeleteTarget?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = mode !is MaintenanceMode.Overview || deleteTarget != null) {
        if (deleteTarget != null) deleteTarget = null else showDiscardDialog = true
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
                        mode = MaintenanceMode.Overview
                    },
                ) { Text("Descartar") }
            },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text("Cancelar") } },
        )
    }

    deleteTarget?.let { target ->
        DeleteLinkedDialog(
            hasLinkedCash = target.hasLinkedCash,
            onDismiss = { deleteTarget = null },
            onConfirm = { deleteLinked ->
                when (target) {
                    is DeleteTarget.Fuel -> {
                        onDeleteFuel(target.id, deleteLinked)
                        onShowUndo("Abastecimento excluido")
                    }
                    is DeleteTarget.Maintenance -> {
                        onDeleteMaintenance(target.id, deleteLinked)
                        onShowUndo("Manutencao excluida")
                    }
                }
                deleteTarget = null
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Manutencao", "Saude financeira e mecanica da moto")

        ReportPeriodSelector(
            period = reportPeriod,
            onPeriodChange = onReportPeriodChange,
            modifier = Modifier.fillMaxWidth(),
        )

        when (val activeMode = mode) {
            MaintenanceMode.Overview -> MaintenanceOverview(
                state = state,
                modifier = Modifier.weight(1f),
                onNewFuel = { mode = MaintenanceMode.FuelForm(null) },
                onNewMaintenance = { mode = MaintenanceMode.MaintenanceForm(null) },
                onEditFuel = { mode = MaintenanceMode.FuelForm(it) },
                onEditMaintenance = { mode = MaintenanceMode.MaintenanceForm(it) },
                onDeleteFuel = { deleteTarget = DeleteTarget.Fuel(it.id, it.transactionId != null) },
                onDeleteMaintenance = { deleteTarget = DeleteTarget.Maintenance(it.id, it.transactionId != null) },
            )
            is MaintenanceMode.FuelForm -> FuelForm(
                record = activeMode.record,
                currentKm = state.summary.currentKm,
                onCancel = { mode = MaintenanceMode.Overview },
                onSave = { km, liters, cents, fuelType, station, note, date, addToCash ->
                    val saved = onSaveFuel(activeMode.record?.id, km, liters, cents, fuelType, station, note, date, addToCash)
                    if (saved) {
                        mode = MaintenanceMode.Overview
                        onShowUndo(if (activeMode.record == null) "Abastecimento salvo" else "Abastecimento atualizado")
                    }
                    saved
                },
                modifier = Modifier.weight(1f),
            )
            is MaintenanceMode.MaintenanceForm -> MaintenanceForm(
                record = activeMode.record,
                onCancel = { mode = MaintenanceMode.Overview },
                onSave = { km, type, description, cents, note, date, addToCash ->
                    onSaveMaintenance(activeMode.record?.id, km, type, description, cents, note, date, addToCash)
                    mode = MaintenanceMode.Overview
                    onShowUndo(if (activeMode.record == null) "Manutencao salva" else "Manutencao atualizada")
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MaintenanceOverview(
    state: MaintenanceUiState,
    modifier: Modifier,
    onNewFuel: () -> Unit,
    onNewMaintenance: () -> Unit,
    onEditFuel: (FuelRecord) -> Unit,
    onEditMaintenance: (MaintenanceRecord) -> Unit,
    onDeleteFuel: (FuelRecord) -> Unit,
    onDeleteMaintenance: (MaintenanceRecord) -> Unit,
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { MotoPanel(state.summary) }
        item { CarePanel(state.careItems) }
        item { QuickActions(onNewFuel, onNewMaintenance) }
        item { Text("Historico recente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (state.recentHistory.isEmpty()) {
            item { EmptyState("Nenhum registro de manutencao ainda.") }
        }
        items(state.recentHistory, key = { "${it::class.simpleName}-${it.id}" }) { item ->
            when (item) {
                is MaintenanceHistoryItem.Fuel -> FuelRow(item.record, onEditFuel, onDeleteFuel)
                is MaintenanceHistoryItem.Service -> MaintenanceRow(item.record, onEditMaintenance, onDeleteMaintenance)
            }
        }
    }
}

@Composable
private fun MotoPanel(summary: MotorcycleSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Painel da moto", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Km atual", if (summary.currentKm > 0) "${summary.currentKm} km" else "Sem dados", modifier = Modifier.weight(1f))
            MetricCard("Media km/l", summary.estimatedAverageKmPerLiter?.let { formatAverageKmPerLiter(it) } ?: "Registre abastecimentos", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Ultimo abastecimento", if (summary.lastFuelCents > 0) formatMoney(summary.lastFuelCents) else "Sem dados", modifier = Modifier.weight(1f))
            MetricCard("Custo por km", summary.averageCostPerKmCents?.let { formatMoney(it) } ?: "Registre abastecimentos", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Combustivel no periodo", formatMoney(summary.periodFuelCents), modifier = Modifier.weight(1f))
            MetricCard("Manutencao no periodo", formatMoney(summary.periodMaintenanceCents), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CarePanel(items: List<MaintenanceCare>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Proximos cuidados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        items.forEach { item ->
            RecordCard {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (item.lastKm == null || item.nextKm == null || item.remainingKm == null) {
                    Text("Registre esta manutencao para calcular.", color = LocalMotoUpColors.current.textSecondary)
                } else {
                    CompactInfoRow("Ultima", "${item.lastKm} km")
                    CompactInfoRow("Proxima", "${item.nextKm} km")
                    val text = if (item.remainingKm >= 0) {
                        "Faltam ${item.remainingKm} km"
                    } else {
                        "Vencido ha ${kotlin.math.abs(item.remainingKm)} km"
                    }
                    Text(text, color = if (item.remainingKm >= 0) LocalMotoUpColors.current.textSecondary else MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun QuickActions(onNewFuel: () -> Unit, onNewMaintenance: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Acoes rapidas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Button(
            onClick = onNewFuel,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Novo abastecimento", fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = onNewMaintenance,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = LocalMotoUpColors.current.cardSecondary,
                contentColor = LocalMotoUpColors.current.textPrimary,
            ),
        ) {
            Text("Nova manutencao", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FuelForm(
    record: FuelRecord?,
    currentKm: Long,
    onCancel: () -> Unit,
    onSave: (Long, Long, Long, String, String, String, Long?, Boolean) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var km by remember(record?.id) { mutableStateOf(record?.currentKm?.toString().orEmpty()) }
    var liters by remember(record?.id) { mutableStateOf(record?.let { String.format(Locale.US, "%.3f", it.litersMilli / 1000.0) }.orEmpty()) }
    var total by remember(record?.id) { mutableStateOf(record?.let { String.format(Locale.US, "%.2f", it.totalCents / 100.0) }.orEmpty()) }
    var fuelType by remember(record?.id) { mutableStateOf(record?.fuelType.orEmpty()) }
    var station by remember(record?.id) { mutableStateOf(record?.station.orEmpty()) }
    var note by remember(record?.id) { mutableStateOf(record?.note.orEmpty()) }
    var date by remember(record?.id) { mutableStateOf(record?.createdAtMillis?.let { formatDate(it) } ?: formatDate(Calendar.getInstance().timeInMillis)) }
    var addToCash by remember(record?.id) { mutableStateOf(record?.transactionId != null) }
    var error by remember { mutableStateOf<String?>(null) }

    FormCard(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text(if (record == null) "Registrar abastecimento" else "Editar abastecimento", style = MaterialTheme.typography.titleLarge)
        NumberField(km, { km = it }, "Km atual da moto", KeyboardType.Number)
        NumberField(liters, { liters = it }, "Litros abastecidos", KeyboardType.Decimal)
        MoneyField(total, { total = it }, "Valor total pago")
        OutlinedTextField(fuelType, { fuelType = it }, label = { Text("Tipo de combustivel opcional") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(station, { station = it }, label = { Text("Posto opcional") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        DateField(date, { date = it })
        OutlinedTextField(note, { note = it }, label = { Text("Observacao opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        CheckboxRow(addToCash, { addToCash = it }, "Adicionar tambem como saida no caixa?")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelRow(
            onSave = {
                val parsedKm = km.toLongOrNull()
                val parsedLiters = parseDecimalToMilli(liters)
                val parsedTotal = parseMoneyToCents(total)
                val parsedDate = parseDate(date)
                if (parsedKm == null || parsedKm <= 0) error = "Informe o km atual."
                else if (record == null && currentKm > 0 && parsedKm < currentKm) error = "Km atual nao pode ser menor que o km anterior."
                else if (parsedLiters == null) error = "Informe litros maiores que zero."
                else if (parsedTotal == null) error = "Informe o valor pago."
                else if (parsedDate == null) error = "Informe a data no formato dd/mm/aaaa."
                else if (!onSave(parsedKm, parsedLiters, parsedTotal, fuelType, station, note, parsedDate, addToCash)) {
                    error = "A quilometragem atual precisa ser maior que a do abastecimento anterior."
                }
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun MaintenanceForm(
    record: MaintenanceRecord?,
    onCancel: () -> Unit,
    onSave: (Long, String, String, Long, String, Long?, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var km by remember(record?.id) { mutableStateOf(record?.currentKm?.toString().orEmpty()) }
    var type by remember(record?.id) { mutableStateOf(record?.type ?: maintenanceTypes.first()) }
    var description by remember(record?.id) { mutableStateOf(record?.description.orEmpty()) }
    var total by remember(record?.id) { mutableStateOf(record?.let { String.format(Locale.US, "%.2f", it.totalCents / 100.0) }.orEmpty()) }
    var date by remember(record?.id) { mutableStateOf(record?.createdAtMillis?.let { formatDate(it) } ?: formatDate(Calendar.getInstance().timeInMillis)) }
    var note by remember(record?.id) { mutableStateOf(record?.note.orEmpty()) }
    var addToCash by remember(record?.id) { mutableStateOf(record?.transactionId != null) }
    var error by remember { mutableStateOf<String?>(null) }

    FormCard(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text(if (record == null) "Registrar manutencao" else "Editar manutencao", style = MaterialTheme.typography.titleLarge)
        Text("Tipo", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            maintenanceTypes.forEach { option ->
                MotoUpSelectableChip(text = option, selected = type == option, onClick = { type = option })
            }
        }
        NumberField(km, { km = it }, "Km atual da moto", KeyboardType.Number)
        MoneyField(total, { total = it }, "Valor gasto")
        OutlinedTextField(description, { description = it }, label = { Text("Descricao") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        DateField(date, { date = it })
        OutlinedTextField(note, { note = it }, label = { Text("Observacao opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        CheckboxRow(addToCash, { addToCash = it }, "Adicionar tambem como saida no caixa?")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SaveCancelRow(
            onSave = {
                val parsedKm = km.toLongOrNull()
                val parsedTotal = parseMoneyToCents(total)
                val parsedDate = parseDate(date)
                if (parsedKm == null || parsedKm <= 0) error = "Informe o km atual."
                else if (parsedTotal == null) error = "Informe o valor gasto."
                else if (description.isBlank()) error = "Informe a descricao."
                else if (parsedDate == null) error = "Informe a data no formato dd/mm/aaaa."
                else onSave(parsedKm, type, description, parsedTotal, note, parsedDate, addToCash)
            },
            onCancel = onCancel,
        )
    }
}

@Composable
private fun FuelRow(record: FuelRecord, onEdit: (FuelRecord) -> Unit, onDelete: (FuelRecord) -> Unit) {
    RecordCard {
        Text("Abastecimento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        CompactInfoRow("Valor", formatMoney(record.totalCents))
        CompactInfoRow("Km", "${record.currentKm} km")
        CompactInfoRow("Litros", formatLiters(record.litersMilli))
        if (record.isConsumptionCalculated && record.calculatedDistanceKm != null && record.litersUsedInCalculationMilli != null) {
            CompactInfoRow("Media", formatAverageKmPerLiter(record.averageKmPerLiter))
            Text(
                "Trecho calculado: ${record.calculatedDistanceKm} km com ${formatLiters(record.litersUsedInCalculationMilli)} = ${formatAverageKmPerLiter(record.averageKmPerLiter)}",
                color = LocalMotoUpColors.current.textSecondary,
            )
            record.costPerKmCents?.let { CompactInfoRow("Custo/km", formatMoney(it)) }
        } else {
            CompactInfoRow("Media", "aguardando proximo abastecimento")
            Text(
                "Este abastecimento sera usado para calcular a media no proximo abastecimento.",
                color = LocalMotoUpColors.current.textSecondary,
            )
        }
        if (record.station.isNotBlank()) Text(record.station, color = LocalMotoUpColors.current.textSecondary)
        Text(formatDateTime(record.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = LocalMotoUpColors.current.textSecondary)
        ActionRow(onEdit = { onEdit(record) }, onDelete = { onDelete(record) })
    }
}

@Composable
private fun MaintenanceRow(record: MaintenanceRecord, onEdit: (MaintenanceRecord) -> Unit, onDelete: (MaintenanceRecord) -> Unit) {
    RecordCard {
        Text(record.type, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(record.description)
        CompactInfoRow("Valor", formatMoney(record.totalCents))
        CompactInfoRow("Km", "${record.currentKm} km")
        Text(formatDateTime(record.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = LocalMotoUpColors.current.textSecondary)
        ActionRow(onEdit = { onEdit(record) }, onDelete = { onDelete(record) })
    }
}

@Composable
private fun FormCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MotoUpCard(modifier = modifier, content = content)
}

@Composable
private fun RecordCard(content: @Composable ColumnScope.() -> Unit) {
    MotoUpCard(content = content)
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, keyboardType: KeyboardType) {
    NumberInput(value = value, onValueChange = onValueChange, label = label, keyboardType = keyboardType)
}

@Composable
private fun MoneyField(value: String, onValueChange: (String) -> Unit, label: String) {
    MoneyInput(value = value, onValueChange = onValueChange, label = label)
}

@Composable
private fun DateField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Data (dd/mm/aaaa)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CheckboxRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text)
    }
}

@Composable
private fun SaveCancelRow(onSave: () -> Unit, onCancel: () -> Unit) {
    SaveCancelActions(onSave = onSave, onCancel = onCancel)
}

@Composable
private fun ActionRow(onEdit: () -> Unit, onDelete: () -> Unit) {
    EditDeleteActions(onEdit = onEdit, onDelete = onDelete)
}

@Composable
private fun DeleteLinkedDialog(
    hasLinkedCash: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit,
) {
    var deleteLinked by remember(hasLinkedCash) { mutableStateOf(hasLinkedCash) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluir registro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Deseja excluir este registro?")
                if (hasLinkedCash) {
                    CheckboxRow(deleteLinked, { deleteLinked = it }, "Excluir tambem a saida vinculada no caixa")
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(deleteLinked) }) { Text("Excluir") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun parseDate(value: String): Long? =
    runCatching { maintenanceDateFormatter.parse(value)?.time }.getOrNull()

private sealed interface MaintenanceMode {
    data object Overview : MaintenanceMode
    data class FuelForm(val record: FuelRecord?) : MaintenanceMode
    data class MaintenanceForm(val record: MaintenanceRecord?) : MaintenanceMode
}

private sealed class DeleteTarget(val id: Long, val hasLinkedCash: Boolean) {
    class Fuel(id: Long, hasLinkedCash: Boolean) : DeleteTarget(id, hasLinkedCash)
    class Maintenance(id: Long, hasLinkedCash: Boolean) : DeleteTarget(id, hasLinkedCash)
}
