package com.bootscreen.debtnote.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")

private val base = Typography()

val DebtNoteTypography = Typography(
    headlineLarge = base.headlineLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = base.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = base.titleLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = base.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = base.titleSmall.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = base.bodyLarge.copy(
        lineHeight = 23.sp
    ),
    bodyMedium = base.bodyMedium.copy(
        lineHeight = 20.sp
    ),
    labelLarge = base.labelLarge.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = base.labelMedium.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = base.labelSmall.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
)
