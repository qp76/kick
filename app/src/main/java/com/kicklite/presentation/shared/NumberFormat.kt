package com.kicklite.presentation.shared

import java.util.Locale

/** 999 -> "999", 1234 -> "1,234", 12345 -> "12.3K", 1680000 -> "1.68M", 2500000000 -> "2.5B". */
fun formatCount(value: Long): String {
    val v = if (value < 0) 0 else value
    fun trim(d: Double, suffix: String, decimals: Int): String {
        val s = String.format(Locale.US, "%.${decimals}f", d)
        return (if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s) + suffix
    }
    return when {
        v >= 1_000_000_000L -> trim(v / 1_000_000_000.0, "B", 2)
        v >= 1_000_000L -> trim(v / 1_000_000.0, "M", 2)
        v >= 10_000L -> trim(v / 1_000.0, "K", 1)
        else -> String.format(Locale.US, "%,d", v)
    }
}

fun formatCount(value: Int): String = formatCount(value.toLong())
