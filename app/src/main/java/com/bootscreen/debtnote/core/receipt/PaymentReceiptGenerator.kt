package com.bootscreen.debtnote.core.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.bootscreen.debtnote.core.money.Money
import com.bootscreen.debtnote.core.money.MoneyFormatter
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentEntity
import java.io.File
import java.io.FileOutputStream
import java.time.format.DateTimeFormatter

object PaymentReceiptGenerator {
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun renderBitmap(
        loan: LoanEntity,
        payment: PaymentEntity,
        totalPaidMinor: Long,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val noteLines = payment.note?.trim()?.takeIf { it.isNotEmpty() }?.let { wrapText(it, 36) } ?: emptyList()
        val extraNoteHeight = if (noteLines.isEmpty()) 0 else 56 + (noteLines.size * 42)
        val height = 1140 + extraNoteHeight

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bg = if (darkTheme) Color.parseColor("#000000") else Color.parseColor("#F7F5F0")
        val cardBg = if (darkTheme) Color.parseColor("#0B0B0D") else Color.parseColor("#FFFFFF")
        val border = if (darkTheme) Color.parseColor("#222227") else Color.parseColor("#E5E0D8")
        val ink = if (darkTheme) Color.parseColor("#F3F1ED") else Color.parseColor("#1C1D1A")
        val muted = if (darkTheme) Color.parseColor("#98958E") else Color.parseColor("#6B6A64")
        val accent = if (loan.type == LoanType.BORROWED) {
            if (darkTheme) Color.parseColor("#E09680") else Color.parseColor("#A6523E")
        } else {
            if (darkTheme) Color.parseColor("#7CC497") else Color.parseColor("#2E6B4E")
        }
        val settledGreen = if (darkTheme) Color.parseColor("#7CC497") else Color.parseColor("#2E6B4E")

        canvas.drawColor(bg)

        val cardMargin = 56f
        val cardRect = RectF(cardMargin, cardMargin, width - cardMargin, height - cardMargin)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, cardPaint)
        canvas.drawRoundRect(cardRect, 44f, 44f, borderPaint)

        val left = cardMargin + 64f
        val right = width - cardMargin - 64f
        var y = cardMargin + 88f

        // Brand & badge
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("DEBTNOTE", left, y, brandPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 28f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("PAYMENT RECEIPT", right, y, badgePaint)

        y += 44f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 2f
        }
        canvas.drawLine(left, y, right, y, linePaint)

        // Amount hero
        y += 108f
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 86f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        canvas.drawText(MoneyFormatter.format(Money(payment.amountMinor)), left, y, amountPaint)

        y += 58f
        val directionLabel = if (loan.type == LoanType.BORROWED) {
            "Paid to ${loan.counterpartyName}"
        } else {
            "Received from ${loan.counterpartyName}"
        }
        val directionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(directionLabel, left, y, directionPaint)

        // Dashed divider
        y += 68f
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(14f, 12f), 0f)
        }
        canvas.drawLine(left, y, right, y, dashPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 32f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 32f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }

        val remainingMinor = (loan.totalDueMinor - totalPaidMinor).coerceAtLeast(0L)
        val rows = listOf(
            "Payment date" to payment.paidOn.format(dateFormatter),
            "Total loan amount" to MoneyFormatter.format(Money(loan.totalDueMinor)),
            "Total paid" to MoneyFormatter.format(Money(totalPaidMinor)),
            "Remaining balance" to if (remainingMinor == 0L) "Settled in full" else MoneyFormatter.format(Money(remainingMinor))
        )

        y += 72f
        rows.forEachIndexed { index, (label, value) ->
            canvas.drawText(label, left, y, labelPaint)
            val rowValuePaint = if (index == rows.lastIndex && remainingMinor == 0L) {
                Paint(valuePaint).apply { color = settledGreen }
            } else {
                valuePaint
            }
            canvas.drawText(value, right, y, rowValuePaint)
            y += 74f
        }

        if (noteLines.isNotEmpty()) {
            y += 12f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 52f
            canvas.drawText("Note", left, y, labelPaint)
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                textSize = 31f
            }
            noteLines.forEach { line ->
                y += 42f
                canvas.drawText(line, left, y, notePaint)
            }
        }

        // Footer
        val footerY = height - cardMargin - 60f
        canvas.drawLine(left, footerY - 46f, right, footerY - 46f, dashPaint)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 26f
        }
        canvas.drawText("Offline-first record · DebtNote", left, footerY, footerPaint)
        val idPaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Receipt #${payment.id}", right, footerY, idPaint)

        return bitmap
    }

    fun saveReceiptToCacheForShare(context: Context, bitmap: Bitmap, paymentId: Long): Uri {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "debtnote-receipt-$paymentId.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun saveReceiptToUri(context: Context, bitmap: Bitmap, uri: Uri) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: error("Could not save receipt image.")
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines.take(4)
    }
}
