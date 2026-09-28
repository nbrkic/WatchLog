package com.nemanja.watchlog.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * A dollar amount as short as a label allows: $750, $500K, $30M, $12.5M, $160M, $2.81B. Three significant digits
 * at most, no trailing zeros, always with a dot (like the ratings), and an amount that rounds up to the next
 * unit is written in it ($999.6M is $1B, not $1000M).
 */
fun formatCompactUsd(amount: Long): String {
    if (amount < 1_000) return "$$amount"
    var unit = when {
        amount >= 1_000_000_000 -> 3
        amount >= 1_000_000 -> 2
        else -> 1
    }
    var shown = compactValue(amount, unit)
    if (unit < 3 && shown >= BigDecimal(1000)) {
        unit++
        shown = compactValue(amount, unit)
    }
    return "$" + shown.toPlainString() + "KMB"[unit - 1]
}

/** [amount] in thousands, millions or billions ([unit] 1..3), rounded to what three significant digits allow. */
private fun compactValue(amount: Long, unit: Int): BigDecimal {
    val exact = BigDecimal(amount).divide(BigDecimal(1000).pow(unit))
    val decimals = when {
        exact >= BigDecimal(100) -> 0
        exact >= BigDecimal(10) -> 1
        else -> 2
    }
    return exact.setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros()
}
