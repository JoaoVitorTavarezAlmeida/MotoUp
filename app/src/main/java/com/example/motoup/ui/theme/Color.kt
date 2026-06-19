package com.example.motoup.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class MotoUpColors(
    val background: Color,
    val card: Color,
    val cardSecondary: Color,
    val primary: Color,
    val secondary: Color,
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val dailyGoal: Color,
    val dailyGoalContainer: Color,
)

val DarkMotoUpColors = MotoUpColors(
    background = Color(0xFF121212),
    card = Color(0xFF1E1E1E),
    cardSecondary = Color(0xFF252525),
    primary = Color(0xFFF59E0B),
    secondary = Color(0xFFD97706),
    income = Color(0xFF22C55E),
    incomeContainer = Color(0xFF052E16),
    expense = Color(0xFFEF4444),
    expenseContainer = Color(0xFF450A0A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFD1D5DB),
    border = Color(0xFF374151),
    dailyGoal = Color(0xFFF59E0B),
    dailyGoalContainer = Color(0xFF451A03),
)

val LightMotoUpColors = MotoUpColors(
    background = Color(0xFFF8FAFC),
    card = Color(0xFFFFFFFF),
    cardSecondary = Color(0xFFF1F5F9),
    primary = Color(0xFF2563EB),
    secondary = Color(0xFF1D4ED8),
    income = Color(0xFF16A34A),
    incomeContainer = Color(0xFFDCFCE7),
    expense = Color(0xFFDC2626),
    expenseContainer = Color(0xFFFEE2E2),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    border = Color(0xFFCBD5E1),
    dailyGoal = Color(0xFF2563EB),
    dailyGoalContainer = Color(0xFFDBEAFE),
)

val BrandedMotoUpColors = MotoUpColors(
    background = Color(0xFF18181B),
    card = Color(0xFF27272A),
    cardSecondary = Color(0xFF3F3F46),
    primary = Color(0xFFF97316),
    secondary = Color(0xFFEA580C),
    income = Color(0xFF22C55E),
    incomeContainer = Color(0xFF14532D),
    expense = Color(0xFFEF4444),
    expenseContainer = Color(0xFF450A0A),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFD4D4D8),
    border = Color(0xFF52525B),
    dailyGoal = Color(0xFFF97316),
    dailyGoalContainer = Color(0xFF431407),
)

val LocalMotoUpColors = staticCompositionLocalOf { DarkMotoUpColors }
