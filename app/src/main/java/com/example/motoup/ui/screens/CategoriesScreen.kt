package com.example.motoup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.text.KeyboardOptions
import com.example.motoup.model.CategoryEntity
import com.example.motoup.model.TransactionType
import com.example.motoup.ui.components.EmptyState
import com.example.motoup.ui.components.MotoUpSelectableChip
import com.example.motoup.ui.components.ScreenTitle
import com.example.motoup.ui.components.TypeBadge
import com.example.motoup.ui.components.typeColor
import com.example.motoup.ui.theme.LocalMotoUpColors

@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    onSave: (Long?, String, TransactionType) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalMotoUpColors.current
    var editingId by remember { mutableStateOf<Long?>(null) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.INCOME) }
    var showForm by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    fun clearForm() {
        editingId = null
        name = ""
        type = TransactionType.INCOME
        showForm = false
    }

    BackHandler(enabled = showForm) {
        showDiscardDialog = true
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar alterações?") },
            text = { Text("Os dados digitados ainda não foram salvos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        clearForm()
                    },
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    categoryToDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Tem certeza que deseja excluir?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(category.id)
                        categoryToDelete = null
                    },
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Categorias", "Organize entradas e saídas")

        if (showForm) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
                border = BorderStroke(1.dp, appColors.border),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (editingId == null) "Nova categoria" else "Editar categoria", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome da categoria") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { option ->
                            MotoUpSelectableChip(
                                text = option.label,
                                selected = type == option,
                                onClick = { type = option },
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSave(editingId, name, type)
                            clearForm()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        enabled = name.isNotBlank(),
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(containerColor = typeColor(type)),
                    ) {
                        Text(if (editingId == null) "Cadastrar categoria" else "Salvar alteração", fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { clearForm() }) {
                        Text("Cancelar")
                    }
                }
            }
        } else {
            Button(
                onClick = {
                    editingId = null
                    name = ""
                    type = TransactionType.INCOME
                    showForm = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text("Nova categoria", fontWeight = FontWeight.Bold)
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (categories.isEmpty()) {
                    item { EmptyState("Nenhuma categoria cadastrada.") }
                }
                items(categories, key = { it.id }) { category ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSecondary),
                        border = BorderStroke(1.dp, appColors.border),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                Text(category.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                TypeBadge(category.type)
                            }
                            Row {
                                TextButton(
                                    onClick = {
                                        editingId = category.id
                                        name = category.name
                                        type = category.type
                                        showForm = true
                                    },
                                ) {
                                    Text("Editar")
                                }
                                TextButton(onClick = { categoryToDelete = category }) {
                                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
