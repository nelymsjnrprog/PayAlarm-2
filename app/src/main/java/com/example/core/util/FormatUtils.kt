package com.example.core.util

import com.example.domain.model.CurrencyOption
import java.text.NumberFormat
import java.text.SimpleDateFormat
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
}
