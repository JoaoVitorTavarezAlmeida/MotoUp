package com.example.motoup.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.motoup.model.AppThemeMode

private fun darkScheme(colors: MotoUpColors) = darkColorScheme(
    primary = colors.primary,
    secondary = colors.secondary,
    tertiary = colors.income,
    background = colors.background,
    surface = colors.card,
    surfaceVariant = colors.cardSecondary,
    primaryContainer = colors.dailyGoalContainer,
    secondaryContainer = colors.cardSecondary,
    tertiaryContainer = colors.incomeContainer,
    error = colors.expense,
    errorContainer = colors.expenseContainer,
    outline = colors.border,
    onPrimary = Color(0xFF1A1200),
    onSecondary = Color.White,
    onTertiary = Color(0xFF001B0A),
    onBackground = colors.textPrimary,
    onSurface = colors.textPrimary,
    onSurfaceVariant = colors.textSecondary,
    onPrimaryContainer = colors.textPrimary,
    onSecondaryContainer = colors.textPrimary,
    onTertiaryContainer = colors.textPrimary,
    onError = Color.White,
    onErrorContainer = colors.textPrimary,
)

private fun lightScheme(colors: MotoUpColors) = lightColorScheme(
    primary = colors.primary,
    secondary = colors.secondary,
    tertiary = colors.income,
    background = colors.background,
    surface = colors.card,
    surfaceVariant = colors.cardSecondary,
    primaryContainer = colors.dailyGoalContainer,
    secondaryContainer = colors.cardSecondary,
    tertiaryContainer = colors.incomeContainer,
    error = colors.expense,
    errorContainer = colors.expenseContainer,
    outline = colors.border,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = colors.textPrimary,
    onSurface = colors.textPrimary,
    onSurfaceVariant = colors.textSecondary,
    onPrimaryContainer = colors.textPrimary,
    onSecondaryContainer = colors.textPrimary,
    onTertiaryContainer = colors.textPrimary,
    onError = Color.White,
    onErrorContainer = colors.textPrimary,
)

private val MotoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun MOTOUPTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val appColors = when (themeMode) {
        AppThemeMode.DARK -> DarkMotoUpColors
        AppThemeMode.LIGHT -> LightMotoUpColors
        AppThemeMode.MOTOUP -> BrandedMotoUpColors
    }
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> lightScheme(appColors)
        AppThemeMode.DARK,
        AppThemeMode.MOTOUP -> darkScheme(appColors)
    }

    CompositionLocalProvider(LocalMotoUpColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MotoShapes,
            content = content,
        )
    }
}
