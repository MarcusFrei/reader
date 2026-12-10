package com.example.bookreader.core.settings

import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.HardwareKey
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSettingsTest {
    private val custom = ReaderSettings(
        fontSize = 27.5f,
        fontFamily = FontFamilyOpt.OLD_STANDARD,
        bold = true,
        lineSpacing = 1.7f,
        align = AlignOpt.LEFT,
        dropCap = false,
        width = WidthOpt.NARROW,
        marginLeft = 3, marginRight = 4, marginTop = 5, marginBottom = 6,
        pageFrame = false,
        theme = ThemeOpt.CUSTOM,
        customBg = 0xFF112233.toInt(),
        customFg = 0xFFAABBCC.toInt(),
        brightness = 0.4f,
        autoNight = true,
        nightStartMin = 21 * 60, nightEndMin = 6 * 60,
        orientation = OrientationOpt.LANDSCAPE,
        scrollMode = ScrollMode.SCROLL,
        pageAnim = PageAnim.SLIDE,
        keepScreenOn = false,
        exitGuard = false
    ).withGesture(Zone.CENTER, Gesture.TAP, ReaderAction.NEXT_PAGE)

    @Test fun `every field survives a JSON round trip`() {
        assertEquals(custom, ReaderSettingsJson.decode(ReaderSettingsJson.encode(custom)))
    }

    @Test fun `defaults survive a round trip`() {
        assertEquals(ReaderSettings(), ReaderSettingsJson.decode(ReaderSettingsJson.encode(ReaderSettings())))
    }

    @Test fun `null, empty and corrupted json give defaults instead of crashing`() {
        assertEquals(ReaderSettings(), ReaderSettingsJson.decode(null))
        assertEquals(ReaderSettings(), ReaderSettingsJson.decode(""))
        assertEquals(ReaderSettings(), ReaderSettingsJson.decode("{not json"))
        assertEquals(ReaderSettings(), ReaderSettingsJson.decode("[1,2,3]"))
    }

    @Test fun `missing fields keep their defaults - settings saved by an older version still load`() {
        val old = ReaderSettingsJson.decode("""{"fontSize": 30, "theme": "SEPIA"}""")
        assertEquals(30f, old.fontSize)
        assertEquals(ThemeOpt.SEPIA, old.theme)
        assertEquals(ReaderSettings().fontFamily, old.fontFamily)
        assertEquals(ReaderSettings().gestures, old.gestures)
    }

    @Test fun `unknown enum values fall back to defaults and unknown keys are ignored`() {
        val s = ReaderSettingsJson.decode("""{"theme": "NEON", "fontFamily": "COMIC", "pageAnim": "EXPLODE", "newFeature": 1}""")
        assertEquals(ReaderSettings().theme, s.theme)
        assertEquals(ReaderSettings().fontFamily, s.fontFamily)
        assertEquals(ReaderSettings().pageAnim, s.pageAnim)
    }

    @Test fun `stored gestures override defaults but untouched defaults remain`() {
        val s = ReaderSettingsJson.decode("""{"v": 2, "gestures": {"CENTER|TAP": "NEXT_PAGE"}}""")
        assertEquals(ReaderAction.NEXT_PAGE, s.actionFor(Zone.CENTER, Gesture.TAP))
        assertEquals(ReaderAction.PREV_PAGE, s.actionFor(Zone.LEFT, Gesture.TAP)) // из значений по умолчанию
    }

    @Test fun `actionFor returns NONE for unbound or unknown actions`() {
        val s = ReaderSettings(gestures = mapOf("CENTER|TAP" to "NO_SUCH_ACTION"))
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.CENTER, Gesture.TAP))
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.LEFT, Gesture.LONG_PRESS))
    }

    // ───────── жесты по умолчанию ─────────

    @Test fun `by default the left side turns back and the right side turns forward, anywhere on the side`() {
        val s = ReaderSettings()
        for (zone in listOf(Zone.LEFT_EDGE, Zone.LEFT)) assertEquals(ReaderAction.PREV_PAGE, s.actionFor(zone, Gesture.TAP))
        for (zone in listOf(Zone.RIGHT, Zone.RIGHT_EDGE)) assertEquals(ReaderAction.NEXT_PAGE, s.actionFor(zone, Gesture.TAP))
    }

    @Test fun `by default everything else is unassigned except the centre tap that shows the menu`() {
        val s = ReaderSettings()
        assertEquals(ReaderAction.TOGGLE_UI, s.actionFor(Zone.CENTER, Gesture.TAP))
        for (zone in Zone.entries) {
            assertEquals(ReaderAction.NONE, s.actionFor(zone, Gesture.DOUBLE_TAP))
            assertEquals(ReaderAction.NONE, s.actionFor(zone, Gesture.LONG_PRESS))
            assertEquals(ReaderAction.NONE, s.actionFor(zone, Gesture.VERTICAL_DRAG))
        }
        assertEquals(5, ReaderSettings().gestures.size) // ровно пять назначенных касаний
    }

    @Test fun `the menu can never become unreachable`() {
        val noMenu = ReaderSettings(gestures = emptyMap(), keyBindings = emptyMap())
        assertFalse(noMenu.hasMenuAccess)
        assertEquals(ReaderAction.TOGGLE_UI, noMenu.resolvedAction(Zone.CENTER, Gesture.TAP)) // страховка
        assertEquals(ReaderAction.NONE, noMenu.resolvedAction(Zone.LEFT, Gesture.TAP))

        val menuOnLongPress = noMenu.withGesture(Zone.CENTER, Gesture.LONG_PRESS, ReaderAction.OPEN_SETTINGS)
        assertTrue(menuOnLongPress.hasMenuAccess)
        assertEquals(ReaderAction.NONE, menuOnLongPress.resolvedAction(Zone.CENTER, Gesture.TAP)) // страховка не нужна

        val menuOnKey = noMenu.withKeyAction(HardwareKey.PAGE_UP, ReaderAction.TOGGLE_UI)
        assertTrue(menuOnKey.hasMenuAccess)
    }

    // ───────── миграция версий настроек ─────────

    @Test fun `settings saved by version 1 get the new gesture defaults but keep everything else`() {
        val v1 = """{"fontSize": 24, "theme": "DARK", "gestures": {"LEFT_EDGE|VERTICAL_DRAG": "BRIGHTNESS", "CENTER|DOUBLE_TAP": "ZOOM_TOGGLE", "RIGHT|TAP": "NEXT_PAGE"}}"""
        val s = ReaderSettingsJson.decode(v1)
        assertEquals(24f, s.fontSize)
        assertEquals(ThemeOpt.DARK, s.theme)
        assertEquals(ReaderSettings().gestures, s.gestures)
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.LEFT_EDGE, Gesture.VERTICAL_DRAG))
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.CENTER, Gesture.DOUBLE_TAP))
    }

    @Test fun `version 2 settings keep the users own gestures`() {
        val mine = ReaderSettings().withGesture(Zone.CENTER, Gesture.DOUBLE_TAP, ReaderAction.ZOOM_TOGGLE)
        val loaded = ReaderSettingsJson.decode(ReaderSettingsJson.encode(mine))
        assertEquals(ReaderAction.ZOOM_TOGGLE, loaded.actionFor(Zone.CENTER, Gesture.DOUBLE_TAP))
    }

    @Test fun `encoded settings carry the current version`() {
        assertTrue(ReaderSettingsJson.encode(ReaderSettings()).contains("\"v\":${ReaderSettingsJson.CURRENT_VERSION}"))
    }

    // ───────── кнопки устройства ─────────

    @Test fun `by default volume and page keys turn pages`() {
        val s = ReaderSettings()
        assertEquals(ReaderAction.PREV_PAGE, s.actionForKey(HardwareKey.VOLUME_UP))
        assertEquals(ReaderAction.NEXT_PAGE, s.actionForKey(HardwareKey.VOLUME_DOWN))
        assertEquals(ReaderAction.PREV_PAGE, s.actionForKey(HardwareKey.PAGE_UP))
        assertEquals(ReaderAction.NEXT_PAGE, s.actionForKey(HardwareKey.PAGE_DOWN))
        assertEquals(VolumeKeyMode.UP_PREVIOUS, s.volumeKeyMode)
    }

    @Test fun `volume key mode switches between off and both directions`() {
        val off = ReaderSettings().withVolumeKeyMode(VolumeKeyMode.OFF)
        assertEquals(ReaderAction.NONE, off.actionForKey(HardwareKey.VOLUME_UP))
        assertEquals(ReaderAction.NONE, off.actionForKey(HardwareKey.VOLUME_DOWN))
        assertEquals(VolumeKeyMode.OFF, off.volumeKeyMode)
        assertEquals(ReaderAction.NEXT_PAGE, off.actionForKey(HardwareKey.PAGE_DOWN)) // страничные кнопки не затронуты

        val inverted = off.withVolumeKeyMode(VolumeKeyMode.UP_NEXT)
        assertEquals(ReaderAction.NEXT_PAGE, inverted.actionForKey(HardwareKey.VOLUME_UP))
        assertEquals(ReaderAction.PREV_PAGE, inverted.actionForKey(HardwareKey.VOLUME_DOWN))
        assertEquals(VolumeKeyMode.UP_NEXT, inverted.volumeKeyMode)
    }

    @Test fun `custom key bindings round trip and unknown keys are ignored`() {
        val mine = ReaderSettings().withKeyAction(HardwareKey.VOLUME_UP, ReaderAction.OPEN_TOC)
        val loaded = ReaderSettingsJson.decode(ReaderSettingsJson.encode(mine))
        assertEquals(ReaderAction.OPEN_TOC, loaded.actionForKey(HardwareKey.VOLUME_UP))
        assertEquals(VolumeKeyMode.OFF, loaded.volumeKeyMode) // привязка не «листание»
        val odd = ReaderSettingsJson.decode("""{"v":2,"keys":{"VOLUME_UP":"BOGUS"}}""")
        assertEquals(ReaderAction.NONE, odd.actionForKey(HardwareKey.VOLUME_UP))
        assertEquals(ReaderAction.NEXT_PAGE, odd.actionForKey(HardwareKey.VOLUME_DOWN))
    }

    @Test fun `line break quality defaults to fast and round trips`() {
        assertFalse(ReaderSettings().highQualityBreaks)
        val hq = ReaderSettings(highQualityBreaks = true)
        assertTrue(ReaderSettingsJson.decode(ReaderSettingsJson.encode(hq)).highQualityBreaks)
    }

    @Test fun `system brightness flag`() {
        assertTrue(ReaderSettings().usesSystemBrightness)
        assertFalse(ReaderSettings(brightness = 0.5f).usesSystemBrightness)
    }
}
