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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.motoup.model.AppPreferences
import com.example.motoup.model.AppThemeMode
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.QuickAmountButton
import com.example.motoup.model.QuickAmountType
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.MotoUpSelectableChip
import com.example.motoup.ui.components.ReportPeriodSelector
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.parseMoneyToCents
import com.example.motoup.ui.theme.LocalMotoUpColors
import java.util.Calendar
import java.util.Locale

private val weekDays = listOf(
    Calendar.MONDAY to "Seg",
    Calendar.TUESDAY to "Ter",
    Calendar.WEDNESDAY to "Qua",
    Calendar.THURSDAY to "Qui",
    Calendar.FRIDAY to "Sex",
    Calendar.SATURDAY to "Sab",
    Calendar.SUNDAY to "Dom",
)

@Composable
fun PreferencesScreen(
    preferences: AppPreferences,
    categories: List<CategoryEntity>,
    overlayPermissionGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onSave: (AppPreferences) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    var section by remember { mutableStateOf(PreferencesSection.Overview) }
    var dailyGoalEnabled by remember(preferences) { mutableStateOf(preferences.dailyGoalEnabled) }
    var dailyGoalValue by remember(preferences) { mutableStateOf(formatInput(preferences.dailyGoalCents)) }
    var activeWeekDays by remember(preferences) { mutableStateOf(preferences.activeWeekDays) }
    var themeMode by remember(preferences) { mutableStateOf(preferences.themeMode) }
    var notificationsEnabled by remember(preferences) { mutableStateOf(preferences.notificationsEnabled) }
    var streetModeEnabled by remember(preferences) { mutableStateOf(preferences.streetModeEnabled) }
    var streetModeAllowExpenses by remember(preferences) { mutableStateOf(preferences.streetModeAllowExpenses) }
    var streetModeShowGoalProgressBar by remember(preferences) { mutableStateOf(preferences.streetModeShowGoalProgressBar) }
    var streetModeShowGoalValue by remember(preferences) { mutableStateOf(preferences.streetModeShowGoalValue) }
    var quickButtonsShowInApp by remember(preferences) { mutableStateOf(preferences.quickButtonsShowInApp) }
    var quickButtonsShowInStreetMode by remember(preferences) { mutableStateOf(preferences.quickButtonsShowInStreetMode) }
    var quickButtonValues by remember(preferences) { mutableStateOf(preferences.quickAmountButtons.map { formatInput(it.amountCents) }) }
    var quickButtonTypes by remember(preferences) { mutableStateOf(preferences.quickAmountButtons.map { it.type }) }
    var periodFilter by remember(preferences) { mutableStateOf(preferences.periodFilter) }
    var streetIncomeCategoryIds by remember(preferences) { mutableStateOf(preferences.streetModeIncomeCategoryIds) }
    var streetDefaultIncomeCategoryId by remember(preferences) { mutableStateOf(preferences.streetModeDefaultIncomeCategoryId) }
    var streetExpenseCategoryIds by remember(preferences) { mutableStateOf(preferences.streetModeExpenseCategoryIds) }
    var streetDefaultExpenseCategoryId by remember(preferences) { mutableStateOf(preferences.streetModeDefaultExpenseCategoryId) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val quickButtons = buildQuickButtonsOrNull(quickButtonValues, quickButtonTypes)
    val hasChanges = dailyGoalEnabled != preferences.dailyGoalEnabled ||
        parseMoneyToCents(dailyGoalValue) != preferences.dailyGoalCents ||
        activeWeekDays != preferences.activeWeekDays ||
        themeMode != preferences.themeMode ||
        notificationsEnabled != preferences.notificationsEnabled ||
        streetModeEnabled != preferences.streetModeEnabled ||
        streetModeAllowExpenses != preferences.streetModeAllowExpenses ||
        streetModeShowGoalProgressBar != preferences.streetModeShowGoalProgressBar ||
        streetModeShowGoalValue != preferences.streetModeShowGoalValue ||
        quickButtonsShowInApp != preferences.quickButtonsShowInApp ||
        quickButtonsShowInStreetMode != preferences.quickButtonsShowInStreetMode ||
        quickButtons != preferences.quickAmountButtons ||
        streetIncomeCategoryIds != preferences.streetModeIncomeCategoryIds ||
        streetDefaultIncomeCategoryId != preferences.streetModeDefaultIncomeCategoryId ||
        streetExpenseCategoryIds != preferences.streetModeExpenseCategoryIds ||
        streetDefaultExpenseCategoryId != preferences.streetModeDefaultExpenseCategoryId ||
        periodFilter != preferences.periodFilter

    BackHandler {
        if (section != PreferencesSection.Overview) section = PreferencesSection.Overview
        else if (hasChanges) showDiscardDialog = true
        else onBack()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar alteracoes?") },
            text = { Text("As configuracoes alteradas ainda nao foram salvas.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Cancelar") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Configuracoes", if (section == PreferencesSection.Overview) "Ajustes gerais do MotoUp" else section.title)

        if (section == PreferencesSection.Overview) {
            PreferenceShortcut("Aparencia", "Tema, cores e leitura") { section = PreferencesSection.Appearance }
            PreferenceShortcut("Lancamentos", "Confirmacoes e comportamento do caixa") { section = PreferencesSection.Launches }
            PreferenceShortcut("Botoes rapidos", "Valores, quantidade e tipo + ou -") { section = PreferencesSection.QuickButtons }
            PreferenceShortcut("Modo Rua", "Entradas, saidas, estatisticas e popup") { section = PreferencesSection.StreetMode }
            PreferenceShortcut("Categorias do Modo Rua", "Visiveis e padroes de entrada e saida") { section = PreferencesSection.StreetCategories }
            PreferenceShortcut("Meta diaria", "Valor da meta e dias validos") { section = PreferencesSection.DailyGoal }
            PreferenceShortcut("Resumo e filtros", "Periodo padrao e filtros") { section = PreferencesSection.Reports }
            PreferenceShortcut("Backup e dados", "Dados locais do app") { section = PreferencesSection.Data }
        } else {
            OutlinedButton(onClick = { section = PreferencesSection.Overview }, modifier = Modifier.fillMaxWidth()) {
                Text("Voltar para configuracoes")
            }
        }

        when (section) {
            PreferencesSection.Overview -> Unit
            PreferencesSection.Appearance -> PreferenceCard("Aparencia") {
                AppThemeMode.entries.forEach { option ->
                    RadioRow(option.label, themeMode == option) { themeMode = option }
                }
            }
            PreferencesSection.Launches -> PreferenceCard("Lancamentos") {
                SwitchRow("Mostrar botoes rapidos no app normal", quickButtonsShowInApp) { quickButtonsShowInApp = it }
                SwitchRow("Ativar notificacoes", notificationsEnabled) { notificationsEnabled = it }
                Text("Categorias, historico e edicao continuam nas telas atuais.", color = appColors.textSecondary)
            }
            PreferencesSection.QuickButtons -> PreferenceCard("Botoes rapidos") {
                SwitchRow("Mostrar no app normal", quickButtonsShowInApp) { quickButtonsShowInApp = it }
                SwitchRow("Mostrar no Modo Rua", quickButtonsShowInStreetMode) { quickButtonsShowInStreetMode = it }
                quickButtonValues.forEachIndexed { index, value ->
                    QuickButtonEditor(
                        index = index,
                        value = value,
                        type = quickButtonTypes.getOrElse(index) { QuickAmountType.BOTH },
                        onValueChange = { quickButtonValues = quickButtonValues.withIndexValue(index, it) },
                        onTypeChange = { quickButtonTypes = quickButtonTypes.withIndexValue(index, it) },
                        onRemove = {
                            quickButtonValues = quickButtonValues.removeIndex(index).ifEmpty { listOf("") }
                            quickButtonTypes = quickButtonTypes.removeIndex(index).ifEmpty { listOf(QuickAmountType.BOTH) }
                        },
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (quickButtonValues.size < 8) {
                            quickButtonValues = quickButtonValues + ""
                            quickButtonTypes = quickButtonTypes + QuickAmountType.BOTH
                        }
                    },
                    enabled = quickButtonValues.size < 8,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("+ Adicionar botao", fontWeight = FontWeight.Bold)
                }
            }
            PreferencesSection.StreetMode -> PreferenceCard("Modo Rua") {
                SwitchRow("Ativar Modo Rua", streetModeEnabled) { streetModeEnabled = it }
                SwitchRow("Permitir lancar saidas", streetModeAllowExpenses) { streetModeAllowExpenses = it }
                Text(
                    if (overlayPermissionGranted) "Sobrepor outros apps: Permitido" else "Sobrepor outros apps: Nao permitido",
                    color = if (overlayPermissionGranted) appColors.income else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedButton(onClick = onRequestOverlayPermission, modifier = Modifier.fillMaxWidth()) {
                    Text("Permitir sobrepor outros apps")
                }
                SwitchRow("Mostrar barra de progresso da meta", streetModeShowGoalProgressBar) { streetModeShowGoalProgressBar = it }
                SwitchRow("Mostrar valor da meta", streetModeShowGoalValue) { streetModeShowGoalValue = it }
                SwitchRow("Mostrar botoes rapidos no popup", quickButtonsShowInStreetMode) { quickButtonsShowInStreetMode = it }
            }
            PreferencesSection.StreetCategories -> PreferenceCard("Categorias do Modo Rua") {
                StreetCategoryEditor(
                    title = "Entradas",
                    categories = categories.filter { it.type == TransactionType.INCOME },
                    selectedIds = streetIncomeCategoryIds,
                    defaultId = streetDefaultIncomeCategoryId,
                    onSelectedChange = { streetIncomeCategoryIds = it },
                    onDefaultChange = { streetDefaultIncomeCategoryId = it },
                )
                StreetCategoryEditor(
                    title = "Saidas",
                    categories = categories.filter { it.type == TransactionType.EXPENSE },
                    selectedIds = streetExpenseCategoryIds,
                    defaultId = streetDefaultExpenseCategoryId,
                    onSelectedChange = { streetExpenseCategoryIds = it },
                    onDefaultChange = { streetDefaultExpenseCategoryId = it },
                )
            }
            PreferencesSection.DailyGoal -> PreferenceCard("Meta diaria") {
                SwitchRow("Ativar meta diaria", dailyGoalEnabled) { dailyGoalEnabled = it }
                OutlinedTextField(
                    value = dailyGoalValue,
                    onValueChange = { dailyGoalValue = it },
                    label = { Text("Valor da meta diaria") },
                    prefix = { Text("R$") },
                    singleLine = true,
                    enabled = dailyGoalEnabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Dias ativos", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekDays.forEach { (day, label) ->
                        MotoUpSelectableChip(
                            text = label.uppercase(),
                            selected = activeWeekDays.contains(day),
                            enabled = dailyGoalEnabled,
                            onClick = { activeWeekDays = if (activeWeekDays.contains(day)) activeWeekDays - day else activeWeekDays + day },
                        )
                    }
                }
            }
            PreferencesSection.Reports -> PreferenceCard("Resumo e filtros") {
                ReportPeriodSelector(periodFilter, { periodFilter = it }, modifier = Modifier.fillMaxWidth(), useContainer = false)
            }
            PreferencesSection.Data -> PreferenceCard("Backup e dados") {
                Text("O MotoUp salva os dados localmente neste aparelho.", color = appColors.textSecondary)
                Text("Exportacao, importacao e limpeza podem entrar em uma proxima etapa.", color = appColors.textSecondary)
            }
        }

        if (section != PreferencesSection.Overview) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val dailyGoalCents = parseMoneyToCents(dailyGoalValue)
                    val buttons = buildQuickButtonsOrNull(quickButtonValues, quickButtonTypes)
                    if (dailyGoalEnabled && dailyGoalCents == null) {
                        error = "Informe uma meta diaria valida."
                    } else if (buttons == null) {
                        error = "Confira os valores dos botoes rapidos."
                    } else {
                        error = null
                        onSave(
                            AppPreferences(
                                dailyGoalEnabled = dailyGoalEnabled,
                                dailyGoalCents = dailyGoalCents ?: preferences.dailyGoalCents,
                                activeWeekDays = activeWeekDays.ifEmpty { preferences.activeWeekDays },
                                themeMode = themeMode,
                                notificationsEnabled = notificationsEnabled,
                                streetModeEnabled = streetModeEnabled,
                                streetModeAllowExpenses = streetModeAllowExpenses,
                                streetModeShowGoalProgressBar = streetModeShowGoalProgressBar,
                                streetModeShowGoalValue = streetModeShowGoalValue,
                                quickButtonsShowInApp = quickButtonsShowInApp,
                                quickButtonsShowInStreetMode = quickButtonsShowInStreetMode,
                                quickAmountButtons = buttons,
                                streetModeIncomeCategoryIds = streetIncomeCategoryIds,
                                streetModeDefaultIncomeCategoryId = streetDefaultIncomeCategoryId?.takeIf { it in streetIncomeCategoryIds || streetIncomeCategoryIds.isEmpty() },
                                streetModeExpenseCategoryIds = streetExpenseCategoryIds,
                                streetModeDefaultExpenseCategoryId = streetDefaultExpenseCategoryId?.takeIf { it in streetExpenseCategoryIds || streetExpenseCategoryIds.isEmpty() },
                                periodFilter = periodFilter,
                            )
                        )
                        section = PreferencesSection.Overview
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text("Salvar configuracoes", fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = { if (section == PreferencesSection.Overview) onBack() else section = PreferencesSection.Overview },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (section == PreferencesSection.Overview) "Voltar" else "Cancelar")
        }
    }
}

@Composable
private fun PreferenceShortcut(title: String, subtitle: String, onClick: () -> Unit) {
    PreferenceCard(title) {
        Text(subtitle, color = LocalMotoUpColors.current.textSecondary)
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PreferenceCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val appColors = LocalMotoUpColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
        border = BorderStroke(1.dp, appColors.border),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun QuickButtonEditor(
    index: Int,
    value: String,
    type: QuickAmountType,
    onValueChange: (String) -> Unit,
    onTypeChange: (QuickAmountType) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Botao ${index + 1}", fontWeight = FontWeight.Bold)
            TextButton(onClick = onRemove) {
                Text("Remover", color = MaterialTheme.colorScheme.error)
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("Valor") },
            prefix = { Text("R$") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAmountType.entries.forEach { option ->
                QuickTypeChip(
                    text = option.label,
                    selected = type == option,
                    selectedColor = quickTypeColor(option),
                    onClick = { onTypeChange(option) },
                )
            }
        }
    }
}

@Composable
private fun QuickTypeChip(
    text: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    val colors = LocalMotoUpColors.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) selectedColor else colors.cardSecondary,
            contentColor = if (selected) Color.White else colors.textSecondary,
        ),
        border = BorderStroke(1.dp, if (selected) selectedColor else colors.border),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.height(40.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
        }
    }
}

private fun quickTypeColor(type: QuickAmountType): Color =
    when (type) {
        QuickAmountType.INCOME -> Color(0xFF16A34A)
        QuickAmountType.EXPENSE -> Color(0xFFDC2626)
        QuickAmountType.BOTH -> Color(0xFFF97316)
    }

@Composable
private fun StreetCategoryEditor(
    title: String,
    categories: List<CategoryEntity>,
    selectedIds: Set<Long>,
    defaultId: Long?,
    onSelectedChange: (Set<Long>) -> Unit,
    onDefaultChange: (Long?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.Bold)
        if (categories.isEmpty()) {
            Text("Nenhuma categoria cadastrada para este tipo.", color = LocalMotoUpColors.current.textSecondary)
            return
        }
        Text("Categorias visiveis", color = LocalMotoUpColors.current.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                val isSelected = selectedIds.isEmpty() || category.id in selectedIds
                MotoUpSelectableChip(
                    text = category.name,
                    selected = isSelected,
                    onClick = {
                        val base = if (selectedIds.isEmpty()) categories.map { it.id }.toSet() else selectedIds
                        val next = if (category.id in base) base - category.id else base + category.id
                        onSelectedChange(next)
                        if (defaultId == category.id && category.id !in next) onDefaultChange(next.firstOrNull())
                    },
                )
            }
        }
        Text("Categoria padrao", color = LocalMotoUpColors.current.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val visible = categories.filter { selectedIds.isEmpty() || it.id in selectedIds }
            visible.forEach { category ->
                MotoUpSelectableChip(
                    text = category.name,
                    selected = defaultId == category.id,
                    onClick = { onDefaultChange(category.id) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, modifier = Modifier.weight(1f))
    }
}

private fun buildQuickButtonsOrNull(
    values: List<String>,
    types: List<QuickAmountType>,
): List<QuickAmountButton>? {
    if (values.isEmpty() || values.size > 8) return null
    return values.mapIndexed { index, value ->
        val amount = parseMoneyToCents(value) ?: return null
        QuickAmountButton(amountCents = amount, type = types.getOrElse(index) { QuickAmountType.BOTH })
    }
}

private fun <T> List<T>.withIndexValue(index: Int, value: T): List<T> {
    val next = toMutableList()
    while (next.size <= index) next += value
    next[index] = value
    return next
}

private fun <T> List<T>.removeIndex(index: Int): List<T> =
    filterIndexed { itemIndex, _ -> itemIndex != index }

private fun formatInput(cents: Long): String =
    if (cents <= 0L) "" else "%.2f".format(Locale.US, cents / 100.0)

private enum class PreferencesSection(val title: String) {
    Overview("Configuracoes"),
    Appearance("Aparencia"),
    Launches("Lancamentos"),
    QuickButtons("Botoes rapidos"),
    StreetMode("Modo Rua"),
    StreetCategories("Categorias do Modo Rua"),
    DailyGoal("Meta diaria"),
    Reports("Resumo e filtros"),
    Data("Backup e dados"),
}
