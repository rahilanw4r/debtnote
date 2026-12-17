package com.bootscreen.debtnote.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bootscreen.debtnote.domain.model.LoanStatus

@Composable
fun DebtNoteCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.14f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }
    }
}

@Composable
fun StatusPill(status: LoanStatus, modifier: Modifier = Modifier) {
    val (color, label) = when (status) {
        LoanStatus.OVERDUE -> MaterialTheme.colorScheme.error to "Overdue"
        LoanStatus.DUE_TODAY -> MaterialTheme.colorScheme.tertiary to "Due today"
        LoanStatus.PAID -> MaterialTheme.colorScheme.secondary to "Paid"
        LoanStatus.PARTIALLY_PAID -> MaterialTheme.colorScheme.primary to "Partially paid"
        LoanStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant to "Upcoming"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.13f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyLedgerIllustration(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val strokeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    Canvas(modifier = modifier.size(72.dp)) {
        val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        // Minimal ledger page outline
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(size.width * 0.2f, size.height * 0.14f),
            size = Size(size.width * 0.6f, size.height * 0.72f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = stroke
        )
        // Accent top line
        drawLine(
            color = accentColor,
            start = Offset(size.width * 0.34f, size.height * 0.36f),
            end = Offset(size.width * 0.66f, size.height * 0.36f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Two subtle body lines
        drawLine(
            color = strokeColor,
            start = Offset(size.width * 0.34f, size.height * 0.50f),
            end = Offset(size.width * 0.60f, size.height * 0.50f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = strokeColor,
            start = Offset(size.width * 0.34f, size.height * 0.63f),
            end = Offset(size.width * 0.52f, size.height * 0.63f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
