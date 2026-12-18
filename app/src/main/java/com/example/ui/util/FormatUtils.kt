package com.example.ui.util

import androidx.compose.ui.graphics.Color
import com.example.data.model.CurrencyOption
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private const val DAY_MS = 86_400_000L

    fun formatMoney(amountCents: Long, currencyCode: String, showPlusSign: Boolean = false): String {
        val currency = CurrencyOption.fromCode(currencyCode)
        val absValue = abs(amountCents) / 100.0
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (currency == CurrencyOption.JPY) 0 else 2
            maximumFractionDigits = if (currency == CurrencyOption.JPY) 0 else 2
        }
        val formattedNumber = nf.format(absValue)
        val sign = when {
            amountCents < 0 -> "-"
            showPlusSign && amountCents > 0 -> "+"
            else -> ""
        }
        return "$sign${currency.symbol}$formattedNumber"
    }

    fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return "Never"
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(epochMs))
    }

    fun formatDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "Never"
        return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(Date(epochMs))
    }

    fun daysSince(epochMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
        if (epochMs <= 0L || nowMs <= epochMs) return 0L
        return (nowMs - epochMs) / DAY_MS
    }

    fun isSameCurrentMonth(epochMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val target = Calendar.getInstance().apply { timeInMillis = epochMs }
        val now = Calendar.getInstance().apply { timeInMillis = nowMs }
        return target.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            target.get(Calendar.MONTH) == now.get(Calendar.MONTH)
    }

    fun parseColorHex(hex: String, fallback: Color = Color(0xFF0E4839)): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }

    fun parseDollarsToCents(input: String): Long? {
        val normalized = input.trim().replace(",", "")
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 1_000_000_000.0) return null
        return kotlin.math.round(value * 100.0).toLong()
    }

    fun parseNonNegativeDollarsToCents(input: String): Long? {
        val normalized = input.trim().replace(",", "")
        if (normalized.isEmpty()) return 0L
        val value = normalized.toDoubleOrNull() ?: return null
        if (value < 0.0 || value > 1_000_000_000.0) return null
        return kotlin.math.round(value * 100.0).toLong()
    }
}
