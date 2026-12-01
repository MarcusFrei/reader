package com.example.bookreader.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingTimeTest {
    @Test fun `estimate rounds up and never goes negative`() {
        assertEquals(0, estimateMinutes(0))
        assertEquals(1, estimateMinutes(1))
        assertEquals(1, estimateMinutes(200))
        assertEquals(2, estimateMinutes(201))
        assertEquals(0, estimateMinutes(-50))
        assertEquals(5, estimateMinutes(1000, wordsPerMinute = 200))
    }

    @Test fun `time range inside a day`() {
        assertTrue(isInTimeRange(600, 540, 1080))
        assertTrue(isInTimeRange(540, 540, 1080))
        assertFalse(isInTimeRange(1080, 540, 1080))
        assertFalse(isInTimeRange(0, 540, 1080))
    }

    @Test fun `time range that wraps over midnight`() {
        val start = 22 * 60
        val end = 7 * 60
        assertTrue(isInTimeRange(23 * 60, start, end))
        assertTrue(isInTimeRange(0, start, end))
        assertTrue(isInTimeRange(6 * 60 + 59, start, end))
        assertFalse(isInTimeRange(7 * 60, start, end))
        assertFalse(isInTimeRange(12 * 60, start, end))
        assertTrue(isInTimeRange(start, start, end))
    }

    @Test fun `empty range matches nothing`() {
        assertFalse(isInTimeRange(100, 100, 100))
    }
}
