package com.example.core.util

import com.example.domain.model.CurrencyOption
import com.example.domain.model.PayCycle
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale

object FormatUtils {

    fun formatMoney(amountCents: Long, currencyCode: String): String {
        val majorUnits = amountCents / 100.0
        val option = CurrencyOption.entries.firstOrNull { it.code == currencyCode }
        return runCatching {
            val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
            nf.currency = Currency.getInstance(currencyCode)
            nf.format(majorUnits)
        }.getOrElse {
            val symbol = option?.symbol ?: "$currencyCode "
            String.format(Locale.US, "%s%.2f", symbol, majorUnits)
        }
    }

    fun formatDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatDateOnly(epochMillis: Long): String {
        val sdf = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatDayLabel(epochMillis: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val dayDiff = target.get(Calendar.DAY_OF_YEAR) - now.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "Today"
            sameYear && dayDiff == 1 -> "Tomorrow"
            else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(epochMillis))
        }
    }

    fun formatDateShort(epochMillis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatTimeOnly(epochMillis: Long): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun parseAmountToCents(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("$", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed < 0) return null
        return Math.round(parsed * 100.0)
    }

    fun startOfDayMillis(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun dayKey(epochMillis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    /**
     * Computes the first payment due date from a worker's chosen start date/time and pay cycle.
     * - One-time: due at the selected start date/time.
     * - Recurring: advances one full cycle (1 day, 7 days, 14 days, or 1 calendar month).
     */
    fun calculateFirstDueMillis(startDateMillis: Long, payCycle: PayCycle): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
        when (payCycle) {
            PayCycle.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            PayCycle.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            PayCycle.BIWEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 14)
            PayCycle.MONTHLY -> cal.add(Calendar.MONTH, 1)
            PayCycle.CUSTOM -> Unit
        }
        return cal.timeInMillis
    }
}
