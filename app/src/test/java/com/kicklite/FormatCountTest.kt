package com.kicklite

import com.kicklite.presentation.shared.formatCount
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatCountTest {
    @Test fun small_numbers_use_separators() {
        assertEquals("999", formatCount(999))
        assertEquals("1,234", formatCount(1234))
    }

    @Test fun thousands_use_k() {
        assertEquals("12.3K", formatCount(12_345))
        assertEquals("10K", formatCount(10_000))
    }

    @Test fun millions_and_billions() {
        assertEquals("1.68M", formatCount(1_680_000))
        assertEquals("2.5B", formatCount(2_500_000_000L))
    }

    @Test fun negative_is_clamped_to_zero() {
        assertEquals("0", formatCount(-5))
    }
}
