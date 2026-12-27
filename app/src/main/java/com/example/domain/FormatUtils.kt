package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object FormatUtils {
    private val integerFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat =
            DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }
    private val decimalFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat =
            DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    }

    fun formatAmount(
        amount: Double,
        currency: CurrencyOption,
        languageCode: String
    ): String {
        val hasDecimals = amount % 1.0 != 0.0
        val formatter = if (hasDecimals) decimalFormatter.get()!! else integerFormatter.get()!!
        val formattedNumber = formatter.format(amount)
        return if (languageCode == "ar") {
            "$formattedNumber ${currency.symbolAr}"
        } else {
            when (currency) {
                CurrencyOption.USD, CurrencyOption.EUR, CurrencyOption.GBP -> "${currency.symbolEn}$formattedNumber"
                else -> "$formattedNumber ${currency.symbolEn}"
            }
        }
    }

    /**
     * Parses numeric input cleanly, supporting both Western and Arabic-Indic digits (٠١٢٣٤٥٦٧٨٩)
     * as well as comma/Arabic decimal separators.
     */
    fun parseAmountInput(raw: String): Double? {
        if (raw.isBlank()) return null
        val normalized = buildString {
            raw.trim().forEach { ch ->
                when (ch) {
                    in '٠'..'٩' -> append('0' + (ch - '٠'))
                    in '۰'..'۹' -> append('0' + (ch - '۰'))
                    '٫', ',' -> append('.')
                    ' ' -> Unit
                    else -> append(ch)
                }
            }
        }
        return normalized.toDoubleOrNull()
    }
}
