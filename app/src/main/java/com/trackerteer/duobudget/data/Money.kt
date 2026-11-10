package com.trackerteer.duobudget.data

import java.text.NumberFormat
import java.util.Locale

/**
 * Money helpers. Everything inside the app is a Long count of centavos,
 * so there is never a floating-point rounding surprise.
 */

private val grouping: NumberFormat = NumberFormat.getIntegerInstance(Locale.US)

/** 123450 -> "₱1,234.50" */
fun formatMoney(cents: Long, withSymbol: Boolean = true): String {
    val negative = cents < 0
    val abs = kotlin.math.abs(cents)
    val pesos = abs / 100
    val centavos = abs % 100
    val body = grouping.format(pesos) + "." + centavos.toString().padStart(2, '0')
    return buildString {
        if (negative) append("-")
        if (withSymbol) append("₱")
        append(body)
    }
}

/** "1,234.5" / "₱250" / "80" -> centavos, or null when the text is not a number. */
fun parseAmountToCents(text: String): Long? {
    val cleaned = text.replace("₱", "").replace(",", "").trim()
    if (cleaned.isEmpty()) return null
    if (!Regex("^\\d*(\\.\\d{0,2})?$").matches(cleaned)) return null
    val parts = cleaned.split(".")
    val pesos = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null
    val centavosText = if (parts.size > 1) parts[1] else ""
    val centavos = when (centavosText.length) {
        0 -> 0L
        1 -> centavosText.toLong() * 10
        else -> centavosText.toLong()
    }
    return pesos * 100 + centavos
}

/** Centavos -> editable text for the amount field, e.g. 25050 -> "250.50" */
fun centsToInput(cents: Long): String {
    if (cents == 0L) return ""
    val pesos = cents / 100
    val centavos = cents % 100
    return if (centavos == 0L) pesos.toString()
    else pesos.toString() + "." + centavos.toString().padStart(2, '0')
}
