package com.example.bookreader.core.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GesturesTest {
    @Test fun `zones are detected from the x coordinate`() {
        val w = 1000f
        assertEquals(Zone.LEFT_EDGE, zoneOf(0f, w))
        assertEquals(Zone.LEFT_EDGE, zoneOf(99f, w))
        assertEquals(Zone.LEFT, zoneOf(100f, w))
        assertEquals(Zone.LEFT, zoneOf(329f, w))
        assertEquals(Zone.CENTER, zoneOf(500f, w))
        assertEquals(Zone.RIGHT, zoneOf(700f, w))
        assertEquals(Zone.RIGHT_EDGE, zoneOf(901f, w))
        assertEquals(Zone.RIGHT_EDGE, zoneOf(1000f, w))
    }

    @Test fun `continuous actions are allowed only for vertical drag`() {
        assertTrue(ReaderAction.BRIGHTNESS.isAllowedFor(Gesture.VERTICAL_DRAG))
        assertFalse(ReaderAction.BRIGHTNESS.isAllowedFor(Gesture.TAP))
        assertTrue(ReaderAction.NEXT_PAGE.isAllowedFor(Gesture.TAP))
        assertFalse(ReaderAction.NEXT_PAGE.isAllowedFor(Gesture.VERTICAL_DRAG))
        for (g in Gesture.entries) assertTrue(ReaderAction.NONE.isAllowedFor(g))
    }

    @Test fun `default bindings only use allowed actions`() {
        for ((key, value) in defaultGestures()) {
            val gesture = Gesture.valueOf(key.substringAfter('|'))
            assertTrue("$key → $value", ReaderAction.valueOf(value).isAllowedFor(gesture))
        }
    }

    @Test fun `default key bindings only use discrete actions`() {
        for ((key, value) in defaultKeyBindings()) {
            assertTrue(key, HardwareKey.entries.any { it.name == key })
            assertTrue("$key → $value", ReaderAction.valueOf(value).isAllowedFor(Gesture.TAP))
        }
    }

    @Test fun `gesture keys are unique per zone and gesture`() {
        val keys = Zone.entries.flatMap { z -> Gesture.entries.map { g -> gestureKey(z, g) } }
        assertEquals(keys.size, keys.toSet().size)
    }
}
