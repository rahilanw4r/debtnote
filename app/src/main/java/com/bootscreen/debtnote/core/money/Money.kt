package com.bootscreen.debtnote.core.money

import java.math.BigDecimal
import java.math.RoundingMode

/** Exact monetary value stored in minor units (paise for INR). */
@JvmInline
value class Money(val minorUnits: Long) {
    operator fun plus(other: Money) = Money(Math.addExact(minorUnits, other.minorUnits))
    operator fun minus(other: Money) = Money(Math.subtractExact(minorUnits, other.minorUnits))
    val isNegative: Boolean get() = minorUnits < 0
}

object MoneyFormatter {
    fun format(money: Money, currencySymbol: String = "₹"): String {
        val absoluteAmount = BigDecimal.valueOf(money.minorUnits, 2).abs().toPlainString()
        val parts = absoluteAmount.split('.', limit = 2)
        val integerPart = parts[0]
        val groupedInteger = buildString {
            val lastThreeStart = (integerPart.length - 3).coerceAtLeast(0)
            append(integerPart.substring(lastThreeStart))
            var remainingEnd = lastThreeStart
            while (remainingEnd > 0) {
                val groupStart = (remainingEnd - 2).coerceAtLeast(0)
                insert(0, integerPart.substring(groupStart, remainingEnd) + ",")
                remainingEnd = groupStart
            }
        }
        val sign = if (money.minorUnits < 0) "-" else ""
        val fraction = parts.getOrElse(1) { "00" }.padEnd(2, '0')
        return sign + currencySymbol + groupedInteger + "." + fraction
    }

    fun parse(input: String): Money? {
        val normalized = input.trim()
        // Accept plain digits or correctly grouped Indian numerals (1,23,456.78).
        // Removing commas before validation would silently accept malformed input such as "1,,2".
        val validAmount = Regex("[+-]?(?:\\d+|\\d{1,2}(?:,\\d{2})*,\\d{3})(?:\\.\\d{1,2})?")
        if (normalized.isEmpty() || !validAmount.matches(normalized)) return null
        val ungrouped = normalized.replace(",", "")
        return try {
            Money(
                BigDecimal(ungrouped)
                    .movePointRight(2)
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact()
            )
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }
}
