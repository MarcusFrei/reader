package com.example.bookreader.core.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyPressTrackerTest {
    @Test fun `a handled press is consumed together with its repeats and release`() {
        val tracker = KeyPressTracker()
        var calls = 0
        assertTrue(tracker.onDown(24, isRepeat = false) { calls++; true })
        assertTrue(tracker.onDown(24, isRepeat = true) { calls++; true })   // автоповтор: действие не повторяется
        assertTrue(tracker.onDown(24, isRepeat = true) { calls++; true })
        assertEquals(1, calls)
        assertTrue(tracker.onUp(24))
        assertFalse(tracker.onUp(24)) // второй раз — уже нет
    }

    @Test fun `an unhandled press goes to the system including repeats and release`() {
        val tracker = KeyPressTracker()
        assertFalse(tracker.onDown(25, isRepeat = false) { false })
        assertFalse(tracker.onDown(25, isRepeat = true) { true }) // даже если обработчик теперь «согласен», автоповтор не наш
        assertFalse(tracker.onUp(25))
    }

    @Test fun `keys are tracked independently`() {
        val tracker = KeyPressTracker()
        assertTrue(tracker.onDown(24, false) { true })
        assertFalse(tracker.onDown(25, false) { false })
        assertTrue(tracker.onUp(24))
        assertFalse(tracker.onUp(25))
    }

    @Test fun `a new press after release is handled again`() {
        val tracker = KeyPressTracker()
        var calls = 0
        repeat(3) {
            assertTrue(tracker.onDown(24, false) { calls++; true })
            assertTrue(tracker.onUp(24))
        }
        assertEquals(3, calls)
    }
}
