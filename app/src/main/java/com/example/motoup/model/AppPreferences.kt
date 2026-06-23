package com.example.motoup.model

import com.example.motoup.ocr.OcrAreaConfig

data class AppPreferences(
    val dailyGoalEnabled: Boolean = true,
    val dailyGoalCents: Long = DailyGoalSummary.DEFAULT_TARGET_CENTS,
    val activeWeekDays: Set<Int> = setOf(2, 3, 4, 5, 6, 7, 1),
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val notificationsEnabled: Boolean = false,
    val streetModeEnabled: Boolean = false,
    val streetModeAllowExpenses: Boolean = false,
    val streetModeShowGoalProgressBar: Boolean = true,
    val streetModeShowGoalValue: Boolean = true,
    val quickButtonsShowInApp: Boolean = true,
    val quickButtonsShowInStreetMode: Boolean = true,
    val quickAmountButtons: List<QuickAmountButton> = defaultQuickAmountButtons(),
    val streetModeIncomeCategoryIds: Set<Long> = emptySet(),
    val streetModeDefaultIncomeCategoryId: Long? = null,
    val streetModeExpenseCategoryIds: Set<Long> = emptySet(),
    val streetModeDefaultExpenseCategoryId: Long? = null,
    val ocrManualEnabled: Boolean = true,
    val ocrAutoTriggerEnabled: Boolean = false,
    val ocrQuickTileEnabled: Boolean = false,
    val ocrKeepCaptureSessionActive: Boolean = false,
    val ocrAreaConfig: OcrAreaConfig = OcrAreaConfig.Default,
    val periodFilter: PeriodFilter = defaultPeriodFilter(),
)

fun defaultQuickAmountButtons(): List<QuickAmountButton> =
    listOf(5_00L, 10_00L, 15_00L, 20_00L, 50_00L).map { QuickAmountButton(amountCents = it) }
