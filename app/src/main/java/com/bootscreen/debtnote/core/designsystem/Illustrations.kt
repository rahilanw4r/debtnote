package com.bootscreen.debtnote.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cute 2D vector notebook/ledger buddy for empty ledger states.
 * Uses only warm orange (#FF9838) and soft lavender (#A28CFF) accents against the dark canvas.
 */
@Composable
fun LedgerNoteBuddyIllustration(
    accentColor: Color = AccentOrange,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val bodyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val secondaryAccent = if (accentColor == AccentLavender) AccentOrange else AccentLavender
    val faceColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft sparkle dots around the buddy
        drawCircle(color = secondaryAccent, radius = w * 0.045f, center = Offset(w * 0.16f, h * 0.24f))
        drawCircle(color = accentColor.copy(alpha = 0.7f), radius = w * 0.028f, center = Offset(w * 0.85f, h * 0.20f))
        drawCircle(color = secondaryAccent.copy(alpha = 0.55f), radius = w * 0.022f, center = Offset(w * 0.88f, h * 0.68f))

        // Tilted cute notebook body
        rotate(degrees = -5f, pivot = Offset(w * 0.5f, h * 0.54f)) {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(w * 0.22f, h * 0.18f),
                size = Size(w * 0.56f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(w * 0.22f, h * 0.18f),
                size = Size(w * 0.56f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Accent top header tab
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(w * 0.34f, h * 0.12f),
                size = Size(w * 0.32f, h * 0.12f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // Eyes
            drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.40f, h * 0.46f))
            drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.60f, h * 0.46f))
            // Rosy accent cheeks
            drawCircle(color = accentColor.copy(alpha = 0.55f), radius = w * 0.038f, center = Offset(w * 0.34f, h * 0.53f))
            drawCircle(color = accentColor.copy(alpha = 0.55f), radius = w * 0.038f, center = Offset(w * 0.66f, h * 0.53f))
            // Friendly smile
            drawArc(
                color = faceColor,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.43f, h * 0.47f),
                size = Size(w * 0.14f, h * 0.10f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Minimal note lines at bottom
            drawLine(
                color = secondaryAccent,
                start = Offset(w * 0.34f, h * 0.68f),
                end = Offset(w * 0.66f, h * 0.68f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = outlineColor,
                start = Offset(w * 0.34f, h * 0.76f),
                end = Offset(w * 0.54f, h * 0.76f),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Cute 2D vector wallet/coin buddy for dashboard welcome and calm empty upcoming state.
 */
@Composable
fun CoinBuddyIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val accents = LocalDebtNoteAccents.current
    val faceColor = Color(0xFF141414)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Lavender sparkle behind
        drawCircle(color = accents.lavender, radius = w * 0.06f, center = Offset(w * 0.80f, h * 0.24f))
        drawCircle(color = accents.lavender.copy(alpha = 0.55f), radius = w * 0.035f, center = Offset(w * 0.18f, h * 0.76f))

        // Main warm orange coin buddy
        drawCircle(
            color = accents.orange,
            radius = w * 0.32f,
            center = Offset(w * 0.48f, h * 0.52f)
        )
        // Subtle inner rim
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = w * 0.25f,
            center = Offset(w * 0.48f, h * 0.52f),
            style = Stroke(width = 2.dp.toPx())
        )
        // Eyes
        drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.39f, h * 0.48f))
        drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.57f, h * 0.48f))
        // Happy smile
        drawArc(
            color = faceColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.41f, h * 0.50f),
            size = Size(w * 0.14f, h * 0.10f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        // Floating lavender mini coin badge
        drawCircle(
            color = accents.lavender,
            radius = w * 0.12f,
            center = Offset(w * 0.76f, h * 0.68f)
        )
        drawLine(
            color = faceColor,
            start = Offset(w * 0.72f, h * 0.68f),
            end = Offset(w * 0.80f, h * 0.68f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = faceColor,
            start = Offset(w * 0.76f, h * 0.64f),
            end = Offset(w * 0.76f, h * 0.72f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Cute 2D vector mini calendar buddy for empty calendar states.
 */
@Composable
fun CalendarBuddyIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val accents = LocalDebtNoteAccents.current
    val bodyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val faceColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(color = accents.orange, radius = w * 0.04f, center = Offset(w * 0.15f, h * 0.25f))
        drawCircle(color = accents.lavender, radius = w * 0.032f, center = Offset(w * 0.87f, h * 0.72f))

        // Rounded calendar card
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(w * 0.18f, h * 0.22f),
            size = Size(w * 0.64f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(w * 0.18f, h * 0.22f),
            size = Size(w * 0.64f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = 2.dp.toPx())
        )
        // Binding rings
        drawRoundRect(
            color = accents.orange,
            topLeft = Offset(w * 0.30f, h * 0.14f),
            size = Size(w * 0.08f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = accents.lavender,
            topLeft = Offset(w * 0.62f, h * 0.14f),
            size = Size(w * 0.08f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Eyes
        drawCircle(color = faceColor, radius = w * 0.028f, center = Offset(w * 0.39f, h * 0.50f))
        drawCircle(color = faceColor, radius = w * 0.028f, center = Offset(w * 0.61f, h * 0.50f))
        // Relaxed smile
        drawArc(
            color = faceColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.43f, h * 0.52f),
            size = Size(w * 0.14f, h * 0.09f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        // Tiny colored dots representing calm schedule
        drawCircle(color = accents.orange, radius = w * 0.028f, center = Offset(w * 0.38f, h * 0.70f))
        drawCircle(color = accents.lavender, radius = w * 0.028f, center = Offset(w * 0.50f, h * 0.70f))
        drawCircle(color = accents.mint, radius = w * 0.028f, center = Offset(w * 0.62f, h * 0.70f))
    }
}

/**
 * Cute 2D vector padlock buddy for onboarding privacy & app lock screen.
 */
@Composable
fun LockBuddyIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val accents = LocalDebtNoteAccents.current
    val faceColor = Color(0xFF141414)
    val shackleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Sparkles
        drawCircle(color = accents.orange, radius = w * 0.045f, center = Offset(w * 0.84f, h * 0.24f))
        drawCircle(color = accents.lavender.copy(alpha = 0.5f), radius = w * 0.03f, center = Offset(w * 0.16f, h * 0.60f))

        // Lock shackle
        drawArc(
            color = shackleColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.32f, h * 0.16f),
            size = Size(w * 0.36f, h * 0.36f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        // Soft lavender rounded body
        drawRoundRect(
            color = accents.lavender,
            topLeft = Offset(w * 0.22f, h * 0.38f),
            size = Size(w * 0.56f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Friendly eyes
        drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.40f, h * 0.58f))
        drawCircle(color = faceColor, radius = w * 0.032f, center = Offset(w * 0.60f, h * 0.58f))
        // Orange blush cheeks
        drawCircle(color = accents.orange.copy(alpha = 0.7f), radius = w * 0.035f, center = Offset(w * 0.34f, h * 0.64f))
        drawCircle(color = accents.orange.copy(alpha = 0.7f), radius = w * 0.035f, center = Offset(w * 0.66f, h * 0.64f))
        // Smile
        drawArc(
            color = faceColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.44f, h * 0.59f),
            size = Size(w * 0.12f, h * 0.08f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Small whimsical 4-point sparkle badge used in the quick-create / voice AI sheet.
 */
@Composable
fun SparkBuddyIcon(
    tint: Color = AccentLavender,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val accents = LocalDebtNoteAccents.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            quadraticTo(w * 0.54f, h * 0.46f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.54f, h * 0.54f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.46f, h * 0.54f, w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.46f, h * 0.46f, w * 0.50f, h * 0.08f)
            close()
        }
        drawPath(path, color = tint)
        drawCircle(color = accents.orange, radius = w * 0.075f, center = Offset(w * 0.80f, h * 0.22f))
    }
}
