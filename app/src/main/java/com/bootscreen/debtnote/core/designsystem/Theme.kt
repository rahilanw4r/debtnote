package com.bootscreen.debtnote.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class DebtNoteAccentPalette(
    val orange: Color,
    val orangeContainer: Color,
    val lavender: Color,
    val lavenderContainer: Color,
    val mint: Color,
    val mintContainer: Color,
    val pill: Color
)

val LocalDebtNoteAccents = staticCompositionLocalOf {
    DebtNoteAccentPalette(
        orange = AccentOrange,
        orangeContainer = AccentOrangeContainer,
        lavender = AccentLavender,
        lavenderContainer = AccentLavenderContainer,
        mint = AmoledMint,
        mintContainer = AmoledMintContainer,
        pill = AmoledPill
    )
}

private val LightAccents = DebtNoteAccentPalette(
    orange = AccentOrange,
    orangeContainer = LightOrangeContainer,
    lavender = AccentLavender,
    lavenderContainer = LightLavenderContainer,
    mint = LightMint,
    mintContainer = LightMintContainer,
    pill = LightPill
)

private val DarkAccents = DebtNoteAccentPalette(
    orange = AccentOrange,
    orangeContainer = AccentOrangeContainer,
    lavender = AccentLavender,
    lavenderContainer = AccentLavenderContainer,
    mint = AmoledMint,
    mintContainer = AmoledMintContainer,
    pill = AmoledPill
)

private val LightColors = lightColorScheme(
    primary = LightInk,
    onPrimary = Color.White,
    primaryContainer = LightPill,
    onPrimaryContainer = LightInk,
    secondary = LightLavenderContainer,
    onSecondary = AccentLavender,
    secondaryContainer = LightLavenderContainer,
    onSecondaryContainer = LightInk,
    tertiary = AccentOrange,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightCanvas,
    onSurface = LightInk,
    surfaceContainerLowest = LightCanvas,
    surfaceContainerLow = LightCard,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightPill,
    surfaceVariant = LightPill,
    onSurfaceVariant = LightMutedInk,
    outline = LightMutedInk.copy(alpha = 0.45f),
    outlineVariant = LightHairline,
    error = LightRed,
    onError = Color.White,
    errorContainer = LightRedContainer,
    onErrorContainer = LightRed
)

// True AMOLED pitch-black dark theme with stark-white high-contrast CTAs.
private val AmoledColors = darkColorScheme(
    primary = AmoledInk,
    onPrimary = AmoledBlack,
    primaryContainer = AmoledPill,
    onPrimaryContainer = AmoledInk,
    secondary = AmoledMint,
    onSecondary = AmoledBlack,
    secondaryContainer = AmoledMintContainer,
    onSecondaryContainer = AmoledMint,
    tertiary = AccentOrange,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = AmoledInk,
    surface = AmoledBlack,
    onSurface = AmoledInk,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledCard,
    surfaceContainer = AmoledSheet,
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceContainerHighest = AmoledPill,
    surfaceVariant = AmoledPill,
    onSurfaceVariant = AmoledMutedInk,
    outline = AmoledHairline,
    outlineVariant = AmoledHairline,
    error = AmoledRed,
    onError = AmoledBlack,
    errorContainer = AmoledRedContainer,
    onErrorContainer = AmoledRed
)

val DebtNoteShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DebtNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = darkTheme || amoled
    val colors = if (useDark) AmoledColors else LightColors
    val accents = if (useDark) DarkAccents else LightAccents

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

    CompositionLocalProvider(LocalDebtNoteAccents provides accents) {
        MaterialTheme(
            colorScheme = colors,
            typography = DebtNoteTypography,
            shapes = DebtNoteShapes,
            content = content
        )
    }
}
