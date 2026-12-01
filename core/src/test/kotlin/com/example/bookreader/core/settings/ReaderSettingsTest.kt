package com.example.bookreader.core.settings

import com.example.bookreader.core.gestures.Gesture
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
        val s = ReaderSettingsJson.decode("""{"gestures": {"CENTER|TAP": "NEXT_PAGE"}}""")
        assertEquals(ReaderAction.NEXT_PAGE, s.actionFor(Zone.CENTER, Gesture.TAP))
        assertEquals(ReaderAction.PREV_PAGE, s.actionFor(Zone.LEFT, Gesture.TAP)) // из значений по умолчанию
    }

    @Test fun `actionFor returns NONE for unbound or unknown actions`() {
        val s = ReaderSettings(gestures = mapOf("CENTER|TAP" to "NO_SUCH_ACTION"))
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.CENTER, Gesture.TAP))
        assertEquals(ReaderAction.NONE, s.actionFor(Zone.LEFT, Gesture.LONG_PRESS))
    }

    @Test fun `default gestures match the documented behaviour`() {
        val s = ReaderSettings()
        assertEquals(ReaderAction.BRIGHTNESS, s.actionFor(Zone.LEFT_EDGE, Gesture.VERTICAL_DRAG))
        assertEquals(ReaderAction.FONT_SIZE, s.actionFor(Zone.RIGHT_EDGE, Gesture.VERTICAL_DRAG))
        assertEquals(ReaderAction.ZOOM_TOGGLE, s.actionFor(Zone.CENTER, Gesture.DOUBLE_TAP))
        assertEquals(ReaderAction.TOGGLE_UI, s.actionFor(Zone.CENTER, Gesture.TAP))
    }

    @Test fun `system brightness flag`() {
        assertTrue(ReaderSettings().usesSystemBrightness)
        assertFalse(ReaderSettings(brightness = 0.5f).usesSystemBrightness)
    }
}
