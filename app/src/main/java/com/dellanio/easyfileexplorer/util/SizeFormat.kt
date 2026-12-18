package com.dellanio.easyfileexplorer.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val UNITS = listOf("B", "KB", "MB", "GB", "TB", "PB")

/** Decimal units (1 KB = 1000 B), like Android's own storage screens. Returns number and unit apart. */
fun splitSize(bytes: Long, locale: Locale = Locale.getDefault()): Pair<String, String> {
    if (bytes < 1000) return bytes.coerceAtLeast(0).toString() to "B"
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1000 && unit < UNITS.lastIndex) { value /= 1000; unit++ }
    val pattern = if (value >= 100) "0" else "0.#"
    val number = DecimalFormat(pattern, DecimalFormatSymbols.getInstance(locale)).format(value)
    return number to UNITS[unit]
}

fun formatSize(bytes: Long, locale: Locale = Locale.getDefault()): String =
    splitSize(bytes, locale).let { (n, u) -> "$n $u" }
