package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun `small amounts are written in full`() {
        assertEquals("$0", formatCompactUsd(0))
        assertEquals("$750", formatCompactUsd(750))
        assertEquals("$999", formatCompactUsd(999))
    }

    @Test
    fun `thousands millions and billions get their letter`() {
        assertEquals("$500K", formatCompactUsd(500_000))
        assertEquals("$30M", formatCompactUsd(30_000_000))
        assertEquals("$160M", formatCompactUsd(160_000_000))
        assertEquals("$2.81B", formatCompactUsd(2_810_639_100))
    }

    @Test
    fun `three significant digits at most and no trailing zeros`() {
        assertEquals("$12.5M", formatCompactUsd(12_500_000))
        assertEquals("$5.5M", formatCompactUsd(5_500_000))
        assertEquals("$962M", formatCompactUsd(962_301_978))
        assertEquals("$1.14B", formatCompactUsd(1_136_476_240))
        assertEquals("$1B", formatCompactUsd(1_000_000_000))
        assertEquals("$1.5K", formatCompactUsd(1_500))
    }

    @Test
    fun `an amount that rounds up to the next unit is written in it`() {
        assertEquals("$1M", formatCompactUsd(999_600))
        assertEquals("$1B", formatCompactUsd(999_600_000))
        assertEquals("$999M", formatCompactUsd(999_400_000))
    }
}
