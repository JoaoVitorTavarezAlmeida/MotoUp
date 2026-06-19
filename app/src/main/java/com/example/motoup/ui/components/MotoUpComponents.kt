package com.example.motoup.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.PeriodFilterType
import com.example.motoup.model.TransactionType
import com.example.motoup.model.defaultPeriodFilter
import com.example.motoup.ui.format.formatDate
import com.example.motoup.ui.theme.LocalMotoUpColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    val colors = LocalMotoUpColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        if (subtitle != null) {
            Text(subtitle, color = colors.textSecondary)
        }
    }
}

@Composable
fun MotoUpCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalMotoUpColors.current.cardSecondary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalMotoUpColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, colors.border),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun MoneyInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = { Text("R$") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun NumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Number,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun SaveCancelActions(
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Salvar", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancelar")
        }
    }
}

@Composable
fun EditDeleteActions(onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onEdit) { Text("Editar") }
        TextButton(onClick = onDelete) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surface,
) {
    val colors = LocalMotoUpColors.current
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, colors.border),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 5.dp)
                    .background(accent, MaterialTheme.shapes.extraSmall)
            )
            Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    type: TransactionType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = typeColor(type)
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecondaryWideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = LocalMotoUpColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TypeBadge(type: TransactionType, modifier: Modifier = Modifier) {
    val colors = LocalMotoUpColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = typeContainerColor(type),
        contentColor = typeColor(type),
        border = BorderStroke(1.dp, typeColor(type).copy(alpha = 0.35f)),
    ) {
        Text(
            text = type.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    val colors = LocalMotoUpColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.cardSecondary),
        shape = MaterialTheme.shapes.large,
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(text, color = colors.textSecondary)
        }
    }
}

@Composable
fun MotoUpSelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalMotoUpColors.current
    val shape = RoundedCornerShape(50)
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.cardSecondary,
        label = "chipBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        label = "chipText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.border,
        label = "chipBorder",
    )

    Box(
        modifier = modifier
            .height(40.dp)
            .defaultMinSize(minWidth = 56.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ReportPeriodSelector(
    period: PeriodFilter,
    onPeriodChange: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier,
    useContainer: Boolean = true,
) {
    var startText by remember(period) { mutableStateOf(if (period.startDate > 0L) formatDate(period.startDate) else "") }
    var endText by remember(period) { mutableStateOf(if (period.endDate > 0L) formatDate(period.endDate) else "") }
    var dateError by remember { mutableStateOf<String?>(null) }

    var expanded by remember { mutableStateOf(false) }

    val content: @Composable ColumnScope.() -> Unit = {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val label = if (period.type == PeriodFilterType.CUSTOM && period.startDate > 0L && period.endDate > 0L) {
                    "${formatDate(period.startDate)} ate ${formatDate(period.endDate)}"
                } else {
                    period.label
                }
                Text("$label v", fontWeight = FontWeight.SemiBold)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PeriodFilterType.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            expanded = false
                            dateError = null
                            if (option == PeriodFilterType.CUSTOM) {
                                val custom = if (period.startDate > 0L && period.endDate > 0L) {
                                    period.copy(type = PeriodFilterType.CUSTOM)
                                } else {
                                    defaultPeriodFilter(PeriodFilterType.CUSTOM)
                                }
                                startText = formatDate(custom.startDate)
                                endText = formatDate(custom.endDate)
                                onPeriodChange(custom)
                            } else {
                                val next = defaultPeriodFilter(option)
                                startText = formatDate(next.startDate)
                                endText = formatDate(next.endDate)
                                onPeriodChange(next)
                            }
                        },
                    )
                }
            }
        }
        PeriodFilterCustomFields(
            period = period,
            startText = startText,
            endText = endText,
            dateError = dateError,
            onStartTextChange = { startText = it },
            onEndTextChange = { endText = it },
            onErrorChange = { dateError = it },
            onPeriodChange = onPeriodChange,
        )
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        content()
    }
}

@Composable
private fun PeriodFilterCustomFields(
    period: PeriodFilter,
    startText: String,
    endText: String,
    dateError: String?,
    onStartTextChange: (String) -> Unit,
    onEndTextChange: (String) -> Unit,
    onErrorChange: (String?) -> Unit,
    onPeriodChange: (PeriodFilter) -> Unit,
) {
    if (period.type == PeriodFilterType.CUSTOM) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = {
                        onStartTextChange(it)
                        onErrorChange(null)
                    },
                    label = { Text("Data inicial") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = {
                        onEndTextChange(it)
                        onErrorChange(null)
                    },
                    label = { Text("Data final") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
            }
            dateError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val start = parseFilterDate(startText)
                        val end = parseFilterDate(endText)
                        if (start == null || end == null) {
                            onErrorChange("Use datas no formato dd/mm/aaaa.")
                        } else if (end < start) {
                            onErrorChange("A data final precisa ser maior ou igual a inicial.")
                        } else {
                            onErrorChange(null)
                            onPeriodChange(PeriodFilter(PeriodFilterType.CUSTOM, start, end))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text("Aplicar", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onErrorChange(null)
                        onPeriodChange(defaultPeriodFilter(PeriodFilterType.TODAY))
                    },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text("Limpar", fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "${formatDate(period.startDate)} ate ${formatDate(period.endDate)}",
                color = LocalMotoUpColors.current.textSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private val filterDateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).apply {
    isLenient = false
}

private fun parseFilterDate(value: String): Long? =
    runCatching { filterDateFormatter.parse(value.trim())?.time }.getOrNull()

@Composable
fun typeColor(type: TransactionType): Color =
    if (type == TransactionType.INCOME) LocalMotoUpColors.current.income else LocalMotoUpColors.current.expense

@Composable
fun typeContainerColor(type: TransactionType): Color =
    if (type == TransactionType.INCOME) LocalMotoUpColors.current.incomeContainer else LocalMotoUpColors.current.expenseContainer

@Composable
fun CompactInfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    val colors = LocalMotoUpColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f), color = colors.textSecondary)
        Text(
            value,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.End,
        )
    }
}
