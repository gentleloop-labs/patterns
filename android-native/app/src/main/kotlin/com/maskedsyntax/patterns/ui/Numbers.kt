package com.maskedsyntax.patterns.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.text.NumberFormat
import java.util.Locale

/** Flutter's number helpers (`lib/l10n/l10n.dart`), in the app's language. */
class Numbers(locale: Locale) {
    private val integerFormat = NumberFormat.getIntegerInstance(locale)
    private val oneDecimalFormat = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    private val percentFormat = NumberFormat.getPercentInstance(locale)

    /** `formatInteger`: "1,234". */
    fun integer(value: Number): String = integerFormat.format(value)

    /** `formatOneDecimal`: "4.2". */
    fun oneDecimal(value: Double): String = oneDecimalFormat.format(value)

    /** `formatWholePercent`: 42 becomes "42%", in the language's own form ("42 %"). */
    fun wholePercent(value: Int): String = percentFormat.format(value / 100.0)
}

@Composable
fun rememberNumbers(): Numbers {
    val tag = LocalStrings.current.locale
    return remember(tag) { Numbers(Locale.forLanguageTag(tag)) }
}
