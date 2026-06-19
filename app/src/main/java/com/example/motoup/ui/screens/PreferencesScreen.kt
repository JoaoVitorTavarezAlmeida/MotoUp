package com.example.motoup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.motoup.model.AppPreferences
import com.example.motoup.model.AppThemeMode
import com.example.motoup.model.ReportPeriod
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.format.parseMoneyToCents
import com.example.motoup.ui.theme.LocalMotoUpColors
import java.util.Calendar

private val weekDays = listOf(
    Calendar.MONDAY to "Seg",
    Calendar.TUESDAY to "Ter",
    Calendar.WEDNESDAY to "Qua",
    Calendar.THURSDAY to "Qui",
    Calendar.FRIDAY to "Sex",
    Calendar.SATURDAY to "Sab",
    Calendar.SUNDAY to "Dom",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreferencesScreen(
    preferences: AppPreferences,
    overlayPermissionGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onSave: (AppPreferences) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    var dailyGoalEnabled by remember(preferences) { mutableStateOf(preferences.dailyGoalEnabled) }
    var dailyGoalValue by remember(preferences) { mutableStateOf(formatGoalInput(preferences.dailyGoalCents)) }
    var activeWeekDays by remember(preferences) { mutableStateOf(preferences.activeWeekDays) }
    var themeMode by remember(preferences) { mutableStateOf(preferences.themeMode) }
    var notificationsEnabled by remember(preferences) { mutableStateOf(preferences.notificationsEnabled) }
    var streetModeEnabled by remember(preferences) { mutableStateOf(preferences.streetModeEnabled) }
    var streetModeShowGoalProgressBar by remember(preferences) { mutableStateOf(preferences.streetModeShowGoalProgressBar) }
    var streetModeShowGoalValue by remember(preferences) { mutableStateOf(preferences.streetModeShowGoalValue) }
    var reportPeriod by remember(preferences) { mutableStateOf(preferences.reportPeriod) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasChanges = dailyGoalEnabled != preferences.dailyGoalEnabled ||
        parseMoneyToCents(dailyGoalValue) != preferences.dailyGoalCents ||
        activeWeekDays != preferences.activeWeekDays ||
        themeMode != preferences.themeMode ||
        notificationsEnabled != preferences.notificationsEnabled ||
        streetModeEnabled != preferences.streetModeEnabled ||
        streetModeShowGoalProgressBar != preferences.streetModeShowGoalProgressBar ||
        streetModeShowGoalValue != preferences.streetModeShowGoalValue ||
        reportPeriod != preferences.reportPeriod

    BackHandler {
        if (hasChanges) showDiscardDialog = true else onBack()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar alterações?") },
            text = { Text("As preferências alteradas ainda não foram salvas.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancelar")
                }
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
        ScreenTitle("Preferências", "Ajustes gerais do MotoUp")

        PreferenceCard("Meta diária") {
            SwitchRow("Ativar meta diária", dailyGoalEnabled) { dailyGoalEnabled = it }
            OutlinedTextField(
                value = dailyGoalValue,
                onValueChange = { dailyGoalValue = it },
                label = { Text("Valor da meta diária") },
                prefix = { Text("R$") },
                singleLine = true,
                enabled = dailyGoalEnabled,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Dias ativos", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                weekDays.forEach { (day, label) ->
                    WeekDayChip(
                        label = label.uppercase(),
                        selected = activeWeekDays.contains(day),
                        enabled = dailyGoalEnabled,
                        themeMode = themeMode,
                        onClick = {
                            activeWeekDays = if (activeWeekDays.contains(day)) {
                                activeWeekDays - day
                            } else {
                                activeWeekDays + day
                            }
                        },
                    )
                }
            }
        }

        PreferenceCard("Tema") {
            AppThemeMode.entries.forEach { option ->
                RadioRow(
                    text = option.label,
                    selected = themeMode == option,
                    onClick = { themeMode = option },
                )
            }
        }

        PreferenceCard("Notificações") {
            SwitchRow("Ativar notificações", notificationsEnabled) { notificationsEnabled = it }
            Text("Configuração salva localmente. Notificações reais ficam para uma próxima etapa.", color = appColors.textSecondary)
        }

        PreferenceCard("Periodo padrao dos relatorios") {
            ReportPeriod.entries.forEach { option ->
                RadioRow(
                    text = option.label,
                    selected = reportPeriod == option,
                    onClick = { reportPeriod = option },
                )
            }
        }

        PreferenceCard("Modo Rua") {
            SwitchRow("Ativar Modo Rua", streetModeEnabled) { streetModeEnabled = it }
            Text(
                text = if (overlayPermissionGranted) "Sobrepor outros apps: Permitido" else "Sobrepor outros apps: Nao permitido",
                color = if (overlayPermissionGranted) appColors.income else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(onClick = onRequestOverlayPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Permitir sobrepor outros apps")
            }
            SwitchRow("Mostrar barra de progresso da meta no Modo Rua", streetModeShowGoalProgressBar) {
                streetModeShowGoalProgressBar = it
            }
            SwitchRow("Mostrar valor da meta no Modo Rua", streetModeShowGoalValue) {
                streetModeShowGoalValue = it
            }
            Text("Mostra um botão flutuante para registrar corrida rapidamente sobre outros apps.", color = appColors.textSecondary)
        }

        PreferenceCard("Geral") {
            Text("App: MotoUp", fontWeight = FontWeight.Bold)
            Text("Versão: 1.0", color = appColors.textSecondary)
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                val cents = parseMoneyToCents(dailyGoalValue)
                if (dailyGoalEnabled && cents == null) {
                    error = "Informe uma meta diária válida."
                } else {
                    error = null
                    onSave(
                        AppPreferences(
                            dailyGoalEnabled = dailyGoalEnabled,
                            dailyGoalCents = cents ?: preferences.dailyGoalCents,
                            activeWeekDays = activeWeekDays.ifEmpty { preferences.activeWeekDays },
                            themeMode = themeMode,
                            notificationsEnabled = notificationsEnabled,
                            streetModeEnabled = streetModeEnabled,
                            streetModeShowGoalProgressBar = streetModeShowGoalProgressBar,
                            streetModeShowGoalValue = streetModeShowGoalValue,
                            reportPeriod = reportPeriod,
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Salvar preferências", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Voltar")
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
private fun WeekDayChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    themeMode: AppThemeMode,
    onClick: () -> Unit,
) {
    val chipColors = dayChipColors(themeMode)
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) chipColors.activeBackground else chipColors.inactiveBackground,
        label = "weekDayBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) chipColors.activeText else chipColors.inactiveText,
        label = "weekDayText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) chipColors.activeBorder else chipColors.inactiveBorder,
        label = "weekDayBorder",
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .height(42.dp)
            .defaultMinSize(minWidth = 62.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (selected) "✓ $label" else label,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

private data class WeekDayChipColors(
    val activeBackground: Color,
    val activeText: Color,
    val activeBorder: Color,
    val inactiveBackground: Color,
    val inactiveText: Color,
    val inactiveBorder: Color,
)

private fun dayChipColors(themeMode: AppThemeMode): WeekDayChipColors =
    when (themeMode) {
        AppThemeMode.DARK -> WeekDayChipColors(
            activeBackground = Color(0xFFF59E0B),
            activeText = Color(0xFFFFFFFF),
            activeBorder = Color(0xFFF59E0B),
            inactiveBackground = Color(0xFF1E1E1E),
            inactiveText = Color(0xFF9CA3AF),
            inactiveBorder = Color(0xFF374151),
        )

        AppThemeMode.LIGHT -> WeekDayChipColors(
            activeBackground = Color(0xFF2563EB),
            activeText = Color(0xFFFFFFFF),
            activeBorder = Color(0xFF2563EB),
            inactiveBackground = Color(0xFFF8FAFC),
            inactiveText = Color(0xFF6B7280),
            inactiveBorder = Color(0xFFCBD5E1),
        )

        AppThemeMode.MOTOUP -> WeekDayChipColors(
            activeBackground = Color(0xFFF97316),
            activeText = Color(0xFFFFFFFF),
            activeBorder = Color(0xFFF97316),
            inactiveBackground = Color(0xFF27272A),
            inactiveText = Color(0xFFA1A1AA),
            inactiveBorder = Color(0xFF52525B),
        )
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

private fun formatGoalInput(cents: Long): String =
    "%.2f".format(cents / 100.0)
