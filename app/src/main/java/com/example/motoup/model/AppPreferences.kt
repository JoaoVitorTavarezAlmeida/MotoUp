package com.example.motoup.model

data class AppPreferences(
    val dailyGoalEnabled: Boolean = true,
    val dailyGoalCents: Long = DailyGoalSummary.DEFAULT_TARGET_CENTS,
    val activeWeekDays: Set<Int> = setOf(2, 3, 4, 5, 6, 7, 1),
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val notificationsEnabled: Boolean = false,
    val streetModeEnabled: Boolean = false,
    val streetModeShowGoalProgressBar: Boolean = true,
    val streetModeShowGoalValue: Boolean = true,
    val reportPeriod: ReportPeriod = ReportPeriod.TODAY,
)
