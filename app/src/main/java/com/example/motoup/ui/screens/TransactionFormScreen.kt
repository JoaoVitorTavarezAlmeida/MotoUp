package com.example.motoup.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.QuickAmountButton
import com.example.motoup.model.TransactionEntity
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.components.SecondaryWideButton
import com.example.motoup.ui.components.MotoUpSelectableChip
import com.example.motoup.ui.components.TypeBadge
import com.example.motoup.ui.components.typeColor
import com.example.motoup.ui.format.formatMoney
import com.example.motoup.ui.format.parseMoneyToCents
import com.example.motoup.ui.theme.LocalMotoUpColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionFormScreen(
    type: TransactionType,
    categories: List<CategoryEntity>,
    transaction: TransactionEntity?,
    quickAmountButtons: List<QuickAmountButton> = emptyList(),
    showQuickAmountButtons: Boolean = true,
    onSave: (CategoryEntity, Long, String, Boolean) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    val availableCategories = categories.filter { it.type == type }
    val visibleQuickButtons = if (showQuickAmountButtons) {
        quickAmountButtons.filter { it.type.accepts(type) }.take(6)
    } else {
        emptyList()
    }
    var selectedCategory by remember(transaction?.id, availableCategories) {
        mutableStateOf(
            availableCategories.firstOrNull { it.id == transaction?.categoryId }
                ?: availableCategories.firstOrNull()
        )
    }
    var amount by remember(transaction?.id) {
        mutableStateOf(transaction?.let { String.format(Locale.US, "%.2f", it.amountCents / 100.0) } ?: "")
    }
    var description by remember(transaction?.id) { mutableStateOf(transaction?.description.orEmpty()) }
    var countsForDailyGoal by remember(transaction?.id, type) {
        mutableStateOf(transaction?.countsForDailyGoal ?: true)
    }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenTitle(
            title = if (transaction == null) "Nova ${type.label}" else "Editar ${type.label}",
            subtitle = "Valor, categoria e salvar. Sem demora.",
        )

        TypeBadge(type)

        if (availableCategories.isEmpty()) {
            Text("Cadastre uma categoria para continuar.")
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
                border = BorderStroke(1.dp, appColors.border),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Valor") },
                        prefix = { Text("R$") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (visibleQuickButtons.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Valores rapidos", style = MaterialTheme.typography.labelLarge, color = appColors.textSecondary)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                visibleQuickButtons.forEach { quick ->
                                    MotoUpSelectableChip(
                                        text = formatMoney(quick.amountCents),
                                        selected = parseMoneyToCents(amount) == quick.amountCents,
                                        onClick = {
                                            val current = parseMoneyToCents(amount) ?: 0L
                                            amount = String.format(Locale.US, "%.2f", (current + quick.amountCents) / 100.0)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Categoria", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            availableCategories.forEach { category ->
                                MotoUpSelectableChip(
                                    text = category.name,
                                    selected = selectedCategory?.id == category.id,
                                    onClick = { selectedCategory = category },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descrição opcional") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )

                    if (type == TransactionType.INCOME) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = countsForDailyGoal,
                                onCheckedChange = { countsForDailyGoal = it },
                            )
                            Text("Contabilizar para a meta diária")
                        }
                    }

                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                    Button(
                        onClick = {
                            val cents = parseMoneyToCents(amount)
                            val category = selectedCategory
                            if (category == null) {
                                error = "Escolha uma categoria."
                            } else if (cents == null) {
                                error = "Informe um valor maior que zero."
                            } else {
                                onSave(category, cents, description, countsForDailyGoal)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(66.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(containerColor = typeColor(type)),
                    ) {
                        Text("Salvar ${type.label}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        SecondaryWideButton(
            text = "Cancelar",
            onClick = onCancel,
        )
    }
}
