package com.example.motoup

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import com.example.motoup.model.AppNotificationType
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.TransactionType
import com.example.motoup.service.StreetModeOverlayService
import com.example.motoup.ui.screens.CategoriesScreen
import com.example.motoup.ui.screens.HistoryScreen
import com.example.motoup.ui.screens.HomeScreen
import com.example.motoup.ui.screens.MaintenanceScreen
import com.example.motoup.ui.screens.NotificationsScreen
import com.example.motoup.ui.screens.PlanningScreen
import com.example.motoup.ui.screens.PreferencesScreen
import com.example.motoup.ui.screens.PreferencesSection
import com.example.motoup.ui.screens.SummaryScreen
import com.example.motoup.ui.screens.TransactionFormScreen
import com.example.motoup.ui.theme.LocalMotoUpColors
import com.example.motoup.ui.theme.MOTOUPTheme
import com.example.motoup.viewmodel.MaintenanceViewModel
import com.example.motoup.viewmodel.AppNotificationViewModel
import com.example.motoup.viewmodel.MotoUpViewModel
import com.example.motoup.viewmodel.PlanningViewModel
import com.example.motoup.viewmodel.PreferencesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openOcrSettingsRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openOcrSettingsRequest = intent?.action == ACTION_OPEN_OCR_SETTINGS
        enableEdgeToEdge()
        val viewModel = ViewModelProvider(this)[MotoUpViewModel::class.java]
        val maintenanceViewModel = ViewModelProvider(this)[MaintenanceViewModel::class.java]
        val planningViewModel = ViewModelProvider(this)[PlanningViewModel::class.java]
        val notificationViewModel = ViewModelProvider(this)[AppNotificationViewModel::class.java]
        val preferencesViewModel = ViewModelProvider(this)[PreferencesViewModel::class.java]
        setContent {
            MOTOUPTheme(themeMode = preferencesViewModel.preferences.themeMode) {
                MotoUpApp(
                    viewModel,
                    maintenanceViewModel,
                    planningViewModel,
                    notificationViewModel,
                    preferencesViewModel,
                    openOcrSettingsRequest = openOcrSettingsRequest,
                    onOpenOcrSettingsConsumed = { openOcrSettingsRequest = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_OPEN_OCR_SETTINGS) {
            openOcrSettingsRequest = true
        }
    }

    companion object {
        const val ACTION_OPEN_OCR_SETTINGS = "com.example.motoup.OPEN_OCR_SETTINGS"
    }
}

@Composable
fun MotoUpApp(
    viewModel: MotoUpViewModel,
    maintenanceViewModel: MaintenanceViewModel,
    planningViewModel: PlanningViewModel,
    notificationViewModel: AppNotificationViewModel,
    preferencesViewModel: PreferencesViewModel,
    openOcrSettingsRequest: Boolean = false,
    onOpenOcrSettingsConsumed: () -> Unit = {},
) {
    val uiState = viewModel.uiState
    val maintenanceState = maintenanceViewModel.uiState
    val planningState = planningViewModel.uiState
    val notificationsState = notificationViewModel.uiState
    val preferences = preferencesViewModel.preferences
    val appColors = LocalMotoUpColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var formMode by remember { mutableStateOf<FormMode?>(null) }
    var showPreferences by remember { mutableStateOf(false) }
    var preferencesInitialSection by remember { mutableStateOf(PreferencesSection.Overview) }
    var showNotifications by remember { mutableStateOf(false) }
    var showDiscardTransactionDialog by remember { mutableStateOf(false) }
    var isHomeRefreshing by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var waitingForOverlayPermission by remember { mutableStateOf(false) }

    fun refreshFinancialData() {
        viewModel.refreshFinancialData(preferences)
    }

    LaunchedEffect(openOcrSettingsRequest) {
        if (openOcrSettingsRequest) {
            preferencesInitialSection = PreferencesSection.OcrArea
            showPreferences = true
            showNotifications = false
            formMode = null
            onOpenOcrSettingsConsumed()
        }
    }

    fun setReportPeriod(period: PeriodFilter) {
        val updated = preferences.copy(periodFilter = period)
        preferencesViewModel.savePreferences(updated)
        viewModel.refreshFinancialData(updated)
        maintenanceViewModel.refresh()
    }

    fun refreshHomeFromGesture() {
        scope.launch {
            isHomeRefreshing = true
            refreshFinancialData()
            delay(180L)
            isHomeRefreshing = false
        }
    }

    LaunchedEffect(preferences.streetModeEnabled) {
        if (preferences.streetModeEnabled && Settings.canDrawOverlays(context)) {
            StreetModeOverlayService.start(context)
        } else {
            if (preferences.streetModeEnabled && !Settings.canDrawOverlays(context)) {
                preferencesViewModel.savePreferences(preferences.copy(streetModeEnabled = false))
            }
            StreetModeOverlayService.stop(context)
        }
    }

    DisposableEffect(lifecycleOwner, preferences) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshFinancialData()
                if (waitingForOverlayPermission) {
                    waitingForOverlayPermission = false
                    if (Settings.canDrawOverlays(context)) {
                        val updated = preferencesViewModel.preferences.copy(streetModeEnabled = true)
                        preferencesViewModel.savePreferences(updated)
                        StreetModeOverlayService.start(context)
                        scope.launch { snackbarHostState.showSnackbar("Modo Rua ativado") }
                    } else {
                        val updated = preferencesViewModel.preferences.copy(streetModeEnabled = false)
                        preferencesViewModel.savePreferences(updated)
                        StreetModeOverlayService.stop(context)
                        scope.launch { snackbarHostState.showSnackbar(OVERLAY_RESTRICTED_MESSAGE) }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestOverlayPermission() {
        scope.launch {
            snackbarHostState.showSnackbar("Permissão de sobreposição necessária para o Modo Rua")
        }
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
        )
    }

    fun openOverlayPermissionSettings() {
        waitingForOverlayPermission = true
        scope.launch {
            snackbarHostState.showSnackbar("Permissao de sobreposicao necessaria para o Modo Rua")
        }
        val permissionIntent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        runCatching {
            context.startActivity(permissionIntent)
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            }.onFailure {
                waitingForOverlayPermission = false
                scope.launch { snackbarHostState.showSnackbar(OVERLAY_RESTRICTED_MESSAGE) }
            }
        }
    }

    fun setStreetModeEnabled(enabled: Boolean) {
        if (enabled && !Settings.canDrawOverlays(context)) {
            preferencesViewModel.savePreferences(preferences.copy(streetModeEnabled = false))
            StreetModeOverlayService.stop(context)
            showOverlayPermissionDialog = true
            return
        }
        val updated = preferences.copy(streetModeEnabled = enabled)
        preferencesViewModel.savePreferences(updated)
        if (enabled) StreetModeOverlayService.start(context) else StreetModeOverlayService.stop(context)
    }

    fun handleOverlayPermissionClick() {
        if (Settings.canDrawOverlays(context)) {
            scope.launch { snackbarHostState.showSnackbar("Permissao ja concedida") }
        } else {
            showOverlayPermissionDialog = true
        }
    }

    fun showUndoMessage(
        message: String,
        onUndo: () -> Unit,
        title: String = "Mensagem do app",
        type: AppNotificationType = AppNotificationType.SUCCESS,
        reference: String? = null,
    ) {
        notificationViewModel.add(title, message, type, reference)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Desfazer",
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
                notificationViewModel.add(
                    title = "Operação desfeita",
                    message = "Ação desfeita: $message",
                    type = AppNotificationType.UNDO,
                    reference = reference,
                )
            }
        }
    }

    BackHandler(enabled = formMode != null) {
        showDiscardTransactionDialog = true
    }

    if (showDiscardTransactionDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardTransactionDialog = false },
            title = { Text("Descartar alterações?") },
            text = { Text("Os dados digitados ainda não foram salvos.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showDiscardTransactionDialog = false
                        formMode = null
                    },
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDiscardTransactionDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            title = { Text("Permitir Modo Rua") },
            text = {
                Text(
                    "O Modo Rua precisa da permissao \"Aparecer sobre outros apps\". " +
                        "Se o Android bloquear esta permissao para apps instalados fora da loja, " +
                        "tente instalar o APK por um instalador confiavel, liberar as configuracoes restritas do app " +
                        "ou usar uma versao instalada pela Play Store.",
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        openOverlayPermissionSettings()
                    },
                ) {
                    Text("Abrir permissao")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        preferencesViewModel.savePreferences(preferences.copy(streetModeEnabled = false))
                    },
                ) {
                    Text("Agora nao")
                }
            },
        )
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestination.entries.forEach { destination ->
                val selected = currentDestination == destination && formMode == null && !showPreferences && !showNotifications
                item(
                    icon = {
                        Icon(
                            painter = painterResource(destination.icon),
                            contentDescription = destination.label,
                            modifier = Modifier.size(30.dp),
                            tint = if (selected) appColors.primary else appColors.textSecondary,
                        )
                    },
                    selected = selected,
                    onClick = {
                        formMode = null
                        showPreferences = false
                        showNotifications = false
                        currentDestination = destination
                    },
                )
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    snackbar = { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.medium,
                            containerColor = appColors.cardSecondary,
                            contentColor = appColors.textPrimary,
                            actionColor = appColors.primary,
                        )
                    },
                )
            },
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            val activeForm = formMode
            if (showNotifications) {
                NotificationsScreen(
                    state = notificationsState,
                    onBack = { showNotifications = false },
                    onMarkAsRead = notificationViewModel::markAsRead,
                    onMarkAllAsRead = notificationViewModel::markAllAsRead,
                    onClearRead = notificationViewModel::deleteRead,
                    onNextPage = notificationViewModel::nextPage,
                    onPreviousPage = notificationViewModel::previousPage,
                    modifier = contentModifier,
                )
            } else if (showPreferences) {
                PreferencesScreen(
                    preferences = preferences,
                    categories = uiState.categories,
                    overlayPermissionGranted = Settings.canDrawOverlays(context),
                    onRequestOverlayPermission = ::handleOverlayPermissionClick,
                    onSave = { updated ->
                        if (updated.streetModeEnabled && !Settings.canDrawOverlays(context)) {
                            preferencesViewModel.savePreferences(updated.copy(streetModeEnabled = false))
                            StreetModeOverlayService.stop(context)
                            showOverlayPermissionDialog = true
                        } else {
                            preferencesViewModel.savePreferences(updated)
                            if (updated.streetModeEnabled) {
                                StreetModeOverlayService.start(context)
                            } else {
                                StreetModeOverlayService.stop(context)
                            }
                            viewModel.refreshFinancialData(updated)
                            maintenanceViewModel.refresh()
                            showPreferences = false
                        }
                    },
                    onBack = { showPreferences = false },
                    modifier = contentModifier,
                    initialSection = preferencesInitialSection,
                )
            } else if (activeForm != null) {
                val existing = activeForm.transactionId?.let { viewModel.getTransaction(it) }
                val transactionType = existing?.type ?: activeForm.type
                TransactionFormScreen(
                    type = transactionType,
                    categories = uiState.categories,
                    transaction = existing,
                    quickAmountButtons = preferences.quickAmountButtons,
                    showQuickAmountButtons = preferences.quickButtonsShowInApp,
                        onSave = { category, amountCents, description, countsForDailyGoal ->
                        viewModel.saveTransaction(
                            existingId = activeForm.transactionId,
                            type = existing?.type ?: activeForm.type,
                            category = category,
                            amountCents = amountCents,
                            description = description,
                            countsForDailyGoal = countsForDailyGoal,
                        )
                        formMode = null
                        showUndoMessage(
                            message = if (activeForm.transactionId == null) "Movimentação salva" else "Movimentação atualizada",
                            onUndo = { viewModel.undoLastAction() },
                            title = if (activeForm.transactionId == null) "${transactionType.label} cadastrada" else "Movimentação editada",
                            reference = activeForm.transactionId?.toString(),
                        )
                    },
                    onCancel = { formMode = null },
                    modifier = contentModifier,
                )
            } else {
                when (currentDestination) {
                    AppDestination.HOME -> HomeScreen(
                        summary = uiState.summary,
                        dailyGoal = uiState.dailyGoal,
                        unreadNotifications = notificationsState.unreadCount,
                        streetModeEnabled = preferences.streetModeEnabled,
                        onNewTransaction = { formMode = FormMode(type = it) },
                        onOpenNotifications = { showNotifications = true },
                        onOpenPreferences = {
                            preferencesInitialSection = PreferencesSection.Overview
                            showPreferences = true
                        },
                        onToggleStreetMode = ::setStreetModeEnabled,
                        isRefreshing = isHomeRefreshing,
                        onRefresh = ::refreshHomeFromGesture,
                        reportPeriod = uiState.periodFilter,
                        onReportPeriodChange = ::setReportPeriod,
                        modifier = contentModifier,
                    )

                    AppDestination.HISTORY -> HistoryScreen(
                        transactions = uiState.transactions,
                        page = uiState.page,
                        pageCount = uiState.pageCount,
                        sortOrder = uiState.sortOrder,
                        onSortChange = viewModel::setSortOrder,
                        onNextPage = viewModel::nextPage,
                        onPreviousPage = viewModel::previousPage,
                        onEdit = { formMode = FormMode(type = TransactionType.INCOME, transactionId = it) },
                        onDelete = {
                            viewModel.deleteTransaction(it)
                            showUndoMessage(
                                message = "Movimentação excluída",
                                onUndo = { viewModel.undoLastAction() },
                                title = "Movimentação excluída",
                                type = AppNotificationType.WARNING,
                                reference = it.toString(),
                            )
                        },
                        reportPeriod = uiState.periodFilter,
                        onReportPeriodChange = ::setReportPeriod,
                        modifier = contentModifier,
                    )

                    AppDestination.MAINTENANCE -> MaintenanceScreen(
                        state = maintenanceState,
                        onSaveFuel = { id, km, liters, cents, fuelType, station, note, date, addToCash ->
                            val saved = maintenanceViewModel.saveFuel(id, km, liters, cents, fuelType, station, note, date, addToCash)
                            refreshFinancialData()
                            saved
                        },
                        onSaveMaintenance = { id, km, type, description, cents, note, date, addToCash ->
                            maintenanceViewModel.saveMaintenance(id, km, type, description, cents, note, date, addToCash)
                            refreshFinancialData()
                        },
                        onDeleteFuel = { id, deleteLinkedCash ->
                            maintenanceViewModel.deleteFuel(id, deleteLinkedCash)
                            refreshFinancialData()
                        },
                        onDeleteMaintenance = { id, deleteLinkedCash ->
                            maintenanceViewModel.deleteMaintenance(id, deleteLinkedCash)
                            refreshFinancialData()
                        },
                        onShowUndo = { message ->
                            showUndoMessage(
                                message = message,
                                onUndo = {
                                    maintenanceViewModel.undoLastAction()
                                    refreshFinancialData()
                                },
                                title = message,
                            )
                        },
                        reportPeriod = maintenanceState.periodFilter,
                        onReportPeriodChange = ::setReportPeriod,
                        modifier = contentModifier,
                    )

                    AppDestination.PLANNING -> PlanningScreen(
                        state = planningState,
                        onSaveGoal = { name, target, note ->
                            planningViewModel.saveGoal(name, target, note)
                            notificationViewModel.add(
                                title = "Objetivo atualizado",
                                message = "Objetivo atual salvo no planejamento.",
                                type = AppNotificationType.SUCCESS,
                            )
                        },
                        onAddGoalMovement = { value, description, date ->
                            planningViewModel.addGoalMovement(value, description, date)
                            showUndoMessage(
                                message = "Objetivo atualizado",
                                onUndo = { planningViewModel.undoLastPlanningAction() },
                                title = "Objetivo atualizado",
                                reference = value.toString(),
                            )
                        },
                        onSaveWeeklyGoal = { target, onlyDailyGoalEntries ->
                            planningViewModel.saveWeeklyGoal(target, onlyDailyGoalEntries)
                            notificationViewModel.add(
                                title = "Meta semanal atualizada",
                                message = "Meta semanal salva no planejamento.",
                                type = AppNotificationType.SUCCESS,
                            )
                        },
                        onSaveReserve = { target ->
                            planningViewModel.saveReserveGoal(target)
                            notificationViewModel.add(
                                title = "Reserva atualizada",
                                message = "Reserva salva no planejamento.",
                                type = AppNotificationType.SUCCESS,
                            )
                        },
                        onAddReserveMovement = { value, description, date ->
                            planningViewModel.addReserveMovement(value, description, date)
                            showUndoMessage(
                                message = "Reserva atualizada",
                                onUndo = { planningViewModel.undoLastPlanningAction() },
                                title = "Reserva atualizada",
                                reference = value.toString(),
                            )
                        },
                        onSaveCommitment = { id, name, value, installments, firstDue, note, createCashExpense ->
                            val saved = planningViewModel.saveCommitment(id, name, value, installments, firstDue, note, createCashExpense)
                            if (saved) {
                                if (id == null) {
                                    notificationViewModel.add(
                                        title = "Compromisso criado",
                                        message = "Compromisso salvo no planejamento.",
                                        type = AppNotificationType.SUCCESS,
                                    )
                                } else {
                                    showUndoMessage(
                                        message = "Compromisso editado",
                                        onUndo = {
                                            planningViewModel.undoLastPlanningAction()
                                            notificationViewModel.add(
                                                title = "Edição desfeita",
                                                message = "A edição do compromisso foi desfeita.",
                                                type = AppNotificationType.INFO,
                                                reference = id.toString(),
                                            )
                                        },
                                        title = "Compromisso editado",
                                        reference = id.toString(),
                                    )
                                }
                            }
                            saved
                        },
                        onDeleteCommitment = { commitmentId ->
                            if (planningViewModel.deleteCommitment(commitmentId)) {
                                showUndoMessage(
                                    message = "Compromisso excluído",
                                    onUndo = {
                                        planningViewModel.undoLastPlanningAction()
                                        notificationViewModel.add(
                                            title = "Exclusão desfeita",
                                            message = "O compromisso excluído foi restaurado.",
                                            type = AppNotificationType.INFO,
                                            reference = commitmentId.toString(),
                                        )
                                    },
                                    title = "Compromisso excluído",
                                    type = AppNotificationType.WARNING,
                                    reference = commitmentId.toString(),
                                )
                            }
                        },
                        onPayCommitment = { commitmentId ->
                            if (planningViewModel.payCommitmentInstallment(commitmentId)) {
                                refreshFinancialData()
                                showUndoMessage(
                                    message = "Parcela paga",
                                    onUndo = {
                                        planningViewModel.undoLastPlanningAction()
                                        refreshFinancialData()
                                    },
                                    title = "Parcela paga",
                                    reference = commitmentId.toString(),
                                )
                            }
                        },
                        modifier = contentModifier,
                    )

                    AppDestination.SUMMARY -> SummaryScreen(
                        summary = uiState.summary,
                        categoryTotals = uiState.categoryTotals,
                        transactions = uiState.transactions,
                        reportPeriod = uiState.periodFilter,
                        onReportPeriodChange = ::setReportPeriod,
                        modifier = contentModifier,
                    )

                    AppDestination.CATEGORIES -> CategoriesScreen(
                        categories = uiState.categories,
                        onSave = viewModel::saveCategory,
                        onDelete = {
                            viewModel.deleteCategory(it)
                            showUndoMessage(
                                message = "Categoria excluída",
                                onUndo = { viewModel.undoLastCategoryDelete() },
                                title = "Categoria excluída",
                                type = AppNotificationType.WARNING,
                                reference = it.toString(),
                            )
                        },
                        modifier = contentModifier,
                    )
                }
            }
        }
    }
}

private const val OVERLAY_RESTRICTED_MESSAGE =
    "Seu Android bloqueou esta permissao para apps instalados fora da loja. Para usar o Modo Rua, tente instalar o APK via instalador confiavel, liberar configuracoes restritas do app ou usar uma versao instalada pela Play Store."

private data class FormMode(
    val type: TransactionType,
    val transactionId: Long? = null,
)

private enum class AppDestination(
    val label: String,
    val icon: Int,
) {
    HISTORY("Histórico", R.drawable.ic_history_list),
    MAINTENANCE("Manutenção", R.drawable.ic_motorcycle_maintenance),
    HOME("Início", R.drawable.ic_home_dashboard),
    PLANNING("Planejamento", R.drawable.ic_planning_target),
    SUMMARY("Resumo", R.drawable.ic_summary_chart),
    CATEGORIES("Categorias", R.drawable.ic_category_tags),
}
