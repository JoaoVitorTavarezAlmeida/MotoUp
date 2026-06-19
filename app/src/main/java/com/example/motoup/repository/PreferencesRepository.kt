package com.example.motoup.repository

import android.content.Context
import com.example.motoup.model.AppPreferences
import com.example.motoup.model.AppThemeMode
import com.example.motoup.model.ReportPeriod

class PreferencesRepository(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPreferences(): AppPreferences =
        AppPreferences(
            dailyGoalEnabled = preferences.getBoolean(KEY_DAILY_GOAL_ENABLED, true),
            dailyGoalCents = preferences.getLong(KEY_DAILY_GOAL_CENTS, AppPreferences().dailyGoalCents),
            activeWeekDays = preferences.getStringSet(KEY_ACTIVE_WEEK_DAYS, DEFAULT_WEEK_DAYS)
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                .orEmpty()
                .ifEmpty { DEFAULT_WEEK_DAYS.map { it.toInt() }.toSet() },
            themeMode = loadThemeMode(),
            notificationsEnabled = preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, false),
            streetModeEnabled = preferences.getBoolean(KEY_STREET_MODE_ENABLED, false),
            streetModeShowGoalProgressBar = preferences.getBoolean(KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR, true),
            streetModeShowGoalValue = preferences.getBoolean(KEY_STREET_MODE_SHOW_GOAL_VALUE, true),
            reportPeriod = loadReportPeriod(),
        )

    fun savePreferences(appPreferences: AppPreferences) {
        preferences.edit()
            .putBoolean(KEY_DAILY_GOAL_ENABLED, appPreferences.dailyGoalEnabled)
            .putLong(KEY_DAILY_GOAL_CENTS, appPreferences.dailyGoalCents)
            .putStringSet(KEY_ACTIVE_WEEK_DAYS, appPreferences.activeWeekDays.map { it.toString() }.toSet())
            .putString(KEY_THEME_MODE, appPreferences.themeMode.name)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, appPreferences.notificationsEnabled)
            .putBoolean(KEY_STREET_MODE_ENABLED, appPreferences.streetModeEnabled)
            .putBoolean(KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR, appPreferences.streetModeShowGoalProgressBar)
            .putBoolean(KEY_STREET_MODE_SHOW_GOAL_VALUE, appPreferences.streetModeShowGoalValue)
            .putString(KEY_REPORT_PERIOD, appPreferences.reportPeriod.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "motoup_preferences"
        private const val KEY_DAILY_GOAL_ENABLED = "daily_goal_enabled"
        private const val KEY_DAILY_GOAL_CENTS = "daily_goal_cents"
        private const val KEY_ACTIVE_WEEK_DAYS = "active_week_days"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_STREET_MODE_ENABLED = "street_mode_enabled"
        private const val KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR = "street_mode_show_goal_progress_bar"
        private const val KEY_STREET_MODE_SHOW_GOAL_VALUE = "street_mode_show_goal_value"
        private const val KEY_REPORT_PERIOD = "report_period"
        private val DEFAULT_WEEK_DAYS = setOf("1", "2", "3", "4", "5", "6", "7")
    }

    private fun loadThemeMode(): AppThemeMode {
        val stored = preferences.getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        return when (stored) {
            AppThemeMode.LIGHT.name -> AppThemeMode.LIGHT
            AppThemeMode.MOTOUP.name -> AppThemeMode.MOTOUP
            else -> AppThemeMode.DARK
        }
    }

    private fun loadReportPeriod(): ReportPeriod {
        val stored = preferences.getString(KEY_REPORT_PERIOD, ReportPeriod.TODAY.name)
        return ReportPeriod.entries.firstOrNull { it.name == stored } ?: ReportPeriod.TODAY
    }
}
