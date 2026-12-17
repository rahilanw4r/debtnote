package com.bootscreen.debtnote.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = Terracotta,
    secondary = DeepGreen,
    onSecondary = Color.White,
    secondaryContainer = DeepGreenContainer,
    onSecondaryContainer = DeepGreen,
    tertiary = AmberDue,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = SubtleWarm,
    surfaceContainerHigh = SubtleWarm,
    surfaceVariant = SubtleWarm,
    onSurfaceVariant = MutedInk,
    outline = MutedInk.copy(alpha = 0.45f),
    outlineVariant = HairlineLight,
    error = OverdueRed,
    onError = Color.White,
    errorContainer = OverdueRedContainer,
    onErrorContainer = OverdueRed
)

// True AMOLED dark theme used across Dark, AMOLED, and System Dark modes.
private val AmoledColors = darkColorScheme(
    primary = AmoledTerracotta,
    onPrimary = Color(0xFF2D120B),
    primaryContainer = AmoledTerracottaContainer,
    onPrimaryContainer = AmoledTerracotta,
    secondary = AmoledGreen,
    onSecondary = Color(0xFF0A2013),
    secondaryContainer = AmoledGreenContainer,
    onSecondaryContainer = AmoledGreen,
    tertiary = AmoledAmber,
    background = AmoledBlack,
    onBackground = AmoledInk,
    surface = AmoledBlack,
    onSurface = AmoledInk,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledCard,
    surfaceContainer = AmoledCard,
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceVariant = AmoledSurfaceHigh,
    onSurfaceVariant = AmoledMutedInk,
    outline = AmoledMutedInk.copy(alpha = 0.45f),
    outlineVariant = AmoledHairline,
    error = AmoledRed,
    onError = Color(0xFF2E0B09),
    errorContainer = AmoledRedContainer,
    onErrorContainer = AmoledRed
)

@Composable
fun DebtNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = darkTheme || amoled
    val colors = if (useDark) AmoledColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colors.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = DebtNoteTypography,
        content = content
    )
}
