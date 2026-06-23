package com.example.motoup.repository

import android.content.Context
import android.util.Log
import com.example.motoup.model.AppPreferences
import com.example.motoup.model.AppThemeMode
import com.example.motoup.model.PeriodFilter
import com.example.motoup.model.PeriodFilterType
import com.example.motoup.model.QuickAmountButton
import com.example.motoup.model.QuickAmountType
import com.example.motoup.model.defaultPeriodFilter
import com.example.motoup.model.defaultQuickAmountButtons
import com.example.motoup.ocr.OcrAreaConfig
import com.example.motoup.ocr.OcrSettingsManager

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
            streetModeAllowExpenses = preferences.getBoolean(KEY_STREET_MODE_ALLOW_EXPENSES, false),
            streetModeShowGoalProgressBar = preferences.getBoolean(KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR, true),
            streetModeShowGoalValue = preferences.getBoolean(KEY_STREET_MODE_SHOW_GOAL_VALUE, true),
            quickButtonsShowInApp = preferences.getBoolean(KEY_QUICK_BUTTONS_SHOW_IN_APP, true),
            quickButtonsShowInStreetMode = preferences.getBoolean(KEY_QUICK_BUTTONS_SHOW_IN_STREET, true),
            quickAmountButtons = loadQuickButtons(),
            streetModeIncomeCategoryIds = loadLongSet(KEY_STREET_INCOME_CATEGORIES),
            streetModeDefaultIncomeCategoryId = loadLongOrNull(KEY_STREET_DEFAULT_INCOME_CATEGORY),
            streetModeExpenseCategoryIds = loadLongSet(KEY_STREET_EXPENSE_CATEGORIES),
            streetModeDefaultExpenseCategoryId = loadLongOrNull(KEY_STREET_DEFAULT_EXPENSE_CATEGORY),
            ocrManualEnabled = preferences.getBoolean(OcrSettingsManager.KEY_MANUAL_OCR_ENABLED, true),
            ocrAutoTriggerEnabled = preferences.getBoolean(OcrSettingsManager.KEY_AUTO_TRIGGER_OCR_ENABLED, false),
            ocrQuickTileEnabled = preferences.getBoolean(OcrSettingsManager.KEY_QUICK_TILE_OCR_ENABLED, false),
            ocrKeepCaptureSessionActive = preferences.getBoolean(OcrSettingsManager.KEY_KEEP_CAPTURE_SESSION_ACTIVE, false),
            ocrAreaConfig = OcrAreaConfig.load(preferencesContext),
            periodFilter = loadPeriodFilter(),
        )

    fun savePreferences(appPreferences: AppPreferences) {
        logOcrSettingChange(OcrSettingsManager.KEY_MANUAL_OCR_ENABLED, appPreferences.ocrManualEnabled, "Configuracao OCR manual")
        logOcrSettingChange(OcrSettingsManager.KEY_AUTO_TRIGGER_OCR_ENABLED, appPreferences.ocrAutoTriggerEnabled, "Configuracao OCR por gatilho")
        logOcrSettingChange(OcrSettingsManager.KEY_QUICK_TILE_OCR_ENABLED, appPreferences.ocrQuickTileEnabled, "Configuracao Quick Tile")
        logOcrSettingChange(OcrSettingsManager.KEY_KEEP_CAPTURE_SESSION_ACTIVE, appPreferences.ocrKeepCaptureSessionActive, "Configuracao manter sessao")
        preferences.edit()
            .putBoolean(KEY_DAILY_GOAL_ENABLED, appPreferences.dailyGoalEnabled)
            .putLong(KEY_DAILY_GOAL_CENTS, appPreferences.dailyGoalCents)
            .putStringSet(KEY_ACTIVE_WEEK_DAYS, appPreferences.activeWeekDays.map { it.toString() }.toSet())
            .putString(KEY_THEME_MODE, appPreferences.themeMode.name)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, appPreferences.notificationsEnabled)
            .putBoolean(KEY_STREET_MODE_ENABLED, appPreferences.streetModeEnabled)
            .putBoolean(KEY_STREET_MODE_ALLOW_EXPENSES, appPreferences.streetModeAllowExpenses)
            .putBoolean(KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR, appPreferences.streetModeShowGoalProgressBar)
            .putBoolean(KEY_STREET_MODE_SHOW_GOAL_VALUE, appPreferences.streetModeShowGoalValue)
            .putBoolean(KEY_QUICK_BUTTONS_SHOW_IN_APP, appPreferences.quickButtonsShowInApp)
            .putBoolean(KEY_QUICK_BUTTONS_SHOW_IN_STREET, appPreferences.quickButtonsShowInStreetMode)
            .putString(KEY_QUICK_BUTTONS, encodeQuickButtons(appPreferences.quickAmountButtons))
            .putString(KEY_STREET_INCOME_CATEGORIES, encodeLongSet(appPreferences.streetModeIncomeCategoryIds))
            .putLong(KEY_STREET_DEFAULT_INCOME_CATEGORY, appPreferences.streetModeDefaultIncomeCategoryId ?: 0L)
            .putString(KEY_STREET_EXPENSE_CATEGORIES, encodeLongSet(appPreferences.streetModeExpenseCategoryIds))
            .putLong(KEY_STREET_DEFAULT_EXPENSE_CATEGORY, appPreferences.streetModeDefaultExpenseCategoryId ?: 0L)
            .putBoolean(OcrSettingsManager.KEY_MANUAL_OCR_ENABLED, appPreferences.ocrManualEnabled)
            .putBoolean(OcrSettingsManager.KEY_AUTO_TRIGGER_OCR_ENABLED, appPreferences.ocrAutoTriggerEnabled)
            .putBoolean(OcrSettingsManager.KEY_QUICK_TILE_OCR_ENABLED, appPreferences.ocrQuickTileEnabled)
            .putBoolean(OcrSettingsManager.KEY_KEEP_CAPTURE_SESSION_ACTIVE, appPreferences.ocrKeepCaptureSessionActive)
            .putFloat(OcrAreaConfig.KEY_X, appPreferences.ocrAreaConfig.sanitize().xPercent)
            .putFloat(OcrAreaConfig.KEY_Y, appPreferences.ocrAreaConfig.sanitize().yPercent)
            .putFloat(OcrAreaConfig.KEY_WIDTH, appPreferences.ocrAreaConfig.sanitize().widthPercent)
            .putFloat(OcrAreaConfig.KEY_HEIGHT, appPreferences.ocrAreaConfig.sanitize().heightPercent)
            .putString(KEY_REPORT_PERIOD, appPreferences.periodFilter.type.name)
            .putLong(KEY_REPORT_START_DATE, appPreferences.periodFilter.startDate)
            .putLong(KEY_REPORT_END_DATE, appPreferences.periodFilter.endDate)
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
        private const val KEY_STREET_MODE_ALLOW_EXPENSES = "street_mode_allow_expenses"
        private const val KEY_STREET_MODE_SHOW_GOAL_PROGRESS_BAR = "street_mode_show_goal_progress_bar"
        private const val KEY_STREET_MODE_SHOW_GOAL_VALUE = "street_mode_show_goal_value"
        private const val KEY_QUICK_BUTTONS_SHOW_IN_APP = "quick_buttons_show_in_app"
        private const val KEY_QUICK_BUTTONS_SHOW_IN_STREET = "quick_buttons_show_in_street"
        private const val KEY_QUICK_BUTTONS = "quick_buttons"
        private const val KEY_STREET_INCOME_CATEGORIES = "street_mode_income_categories"
        private const val KEY_STREET_DEFAULT_INCOME_CATEGORY = "street_mode_default_income_category"
        private const val KEY_STREET_EXPENSE_CATEGORIES = "street_mode_expense_categories"
        private const val KEY_STREET_DEFAULT_EXPENSE_CATEGORY = "street_mode_default_expense_category"
        private const val KEY_REPORT_PERIOD = "report_period"
        private const val KEY_REPORT_START_DATE = "report_start_date"
        private const val KEY_REPORT_END_DATE = "report_end_date"
        private val DEFAULT_WEEK_DAYS = setOf("1", "2", "3", "4", "5", "6", "7")
    }

    private val preferencesContext = context.applicationContext

    private fun loadThemeMode(): AppThemeMode {
        val stored = preferences.getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        return when (stored) {
            AppThemeMode.LIGHT.name -> AppThemeMode.LIGHT
            AppThemeMode.MOTOUP.name -> AppThemeMode.MOTOUP
            else -> AppThemeMode.DARK
        }
    }

    private fun loadPeriodFilter(): PeriodFilter {
        val stored = preferences.getString(KEY_REPORT_PERIOD, PeriodFilterType.TODAY.name)
        val type = when (stored) {
            "CURRENT_WEEK" -> PeriodFilterType.WEEKLY
            "CURRENT_MONTH" -> PeriodFilterType.MONTHLY
            else -> PeriodFilterType.entries.firstOrNull { it.name == stored } ?: PeriodFilterType.TODAY
        }
        val fallback = defaultPeriodFilter(type)
        return PeriodFilter(
            type = type,
            startDate = preferences.getLong(KEY_REPORT_START_DATE, fallback.startDate),
            endDate = preferences.getLong(KEY_REPORT_END_DATE, fallback.endDate),
        )
    }

    private fun loadQuickButtons(): List<QuickAmountButton> {
        val stored = preferences.getString(KEY_QUICK_BUTTONS, null) ?: return defaultQuickAmountButtons()
        return stored.split("|")
            .mapNotNull { item ->
                val parts = item.split(":")
                val cents = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val type = parts.getOrNull(1)?.let { value ->
                    QuickAmountType.entries.firstOrNull { it.name == value }
                } ?: QuickAmountType.BOTH
                QuickAmountButton(amountCents = cents, type = type)
            }
            .filter { it.amountCents > 0L }
            .ifEmpty { defaultQuickAmountButtons() }
    }

    private fun encodeQuickButtons(buttons: List<QuickAmountButton>): String =
        buttons
            .filter { it.amountCents > 0L }
            .take(8)
            .joinToString("|") { "${it.amountCents}:${it.type.name}" }

    private fun loadLongSet(key: String): Set<Long> =
        preferences.getString(key, null)
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            .orEmpty()

    private fun encodeLongSet(values: Set<Long>): String =
        values.filter { it > 0L }.joinToString(",")

    private fun loadLongOrNull(key: String): Long? =
        preferences.getLong(key, 0L).takeIf { it > 0L }

    private fun logOcrSettingChange(key: String, next: Boolean, label: String) {
        if (preferences.getBoolean(key, false) != next) {
            Log.d("MotoUpOCR", "$label ativada/desativada: $next")
        }
    }
}
