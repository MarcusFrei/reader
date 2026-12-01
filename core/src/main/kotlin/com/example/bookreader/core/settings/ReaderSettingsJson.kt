package com.example.bookreader.core.settings

import com.example.bookreader.core.gestures.defaultGestures
import org.json.JSONObject

/**
 * JSON-кодек настроек. Правила совместимости при обновлениях приложения:
 *  - неизвестные/отсутствующие поля берутся из значений по умолчанию;
 *  - неизвестные значения перечислений заменяются значением по умолчанию;
 *  - повреждённый JSON даёт настройки по умолчанию, а не падение.
 */
object ReaderSettingsJson {

    fun encode(s: ReaderSettings): String = JSONObject().apply {
        put("fontSize", s.fontSize.toDouble())
        put("fontFamily", s.fontFamily.name)
        put("bold", s.bold)
        put("lineSpacing", s.lineSpacing.toDouble())
        put("align", s.align.name)
        put("dropCap", s.dropCap)
        put("width", s.width.name)
        put("mL", s.marginLeft); put("mR", s.marginRight); put("mT", s.marginTop); put("mB", s.marginBottom)
        put("pageFrame", s.pageFrame)
        put("theme", s.theme.name)
        put("customBg", s.customBg); put("customFg", s.customFg)
        put("brightness", s.brightness.toDouble())
        put("autoNight", s.autoNight)
        put("nightStart", s.nightStartMin); put("nightEnd", s.nightEndMin)
        put("orientation", s.orientation.name)
        put("scrollMode", s.scrollMode.name)
        put("pageAnim", s.pageAnim.name)
        put("keepOn", s.keepScreenOn)
        put("exitGuard", s.exitGuard)
        put("gestures", JSONObject(s.gestures))
    }.toString()

    fun decode(json: String?): ReaderSettings {
        if (json.isNullOrBlank()) return ReaderSettings()
        return runCatching { parse(JSONObject(json)) }.getOrDefault(ReaderSettings())
    }

    private fun parse(o: JSONObject): ReaderSettings {
        val d = ReaderSettings()
        val storedGestures = o.optJSONObject("gestures")?.let { g ->
            g.keys().asSequence().map { it.toString() }.associateWith { key -> g.getString(key) }
        }
        return ReaderSettings(
            fontSize = o.optDouble("fontSize", d.fontSize.toDouble()).toFloat(),
            fontFamily = o.enumOr("fontFamily", d.fontFamily),
            bold = o.optBoolean("bold", d.bold),
            lineSpacing = o.optDouble("lineSpacing", d.lineSpacing.toDouble()).toFloat(),
            align = o.enumOr("align", d.align),
            dropCap = o.optBoolean("dropCap", d.dropCap),
            width = o.enumOr("width", d.width),
            marginLeft = o.optInt("mL", d.marginLeft),
            marginRight = o.optInt("mR", d.marginRight),
            marginTop = o.optInt("mT", d.marginTop),
            marginBottom = o.optInt("mB", d.marginBottom),
            pageFrame = o.optBoolean("pageFrame", d.pageFrame),
            theme = o.enumOr("theme", d.theme),
            customBg = o.optInt("customBg", d.customBg),
            customFg = o.optInt("customFg", d.customFg),
            brightness = o.optDouble("brightness", d.brightness.toDouble()).toFloat(),
            autoNight = o.optBoolean("autoNight", d.autoNight),
            nightStartMin = o.optInt("nightStart", d.nightStartMin),
            nightEndMin = o.optInt("nightEnd", d.nightEndMin),
            orientation = o.enumOr("orientation", d.orientation),
            scrollMode = o.enumOr("scrollMode", d.scrollMode),
            pageAnim = o.enumOr("pageAnim", d.pageAnim),
            keepScreenOn = o.optBoolean("keepOn", d.keepScreenOn),
            exitGuard = o.optBoolean("exitGuard", d.exitGuard),
            gestures = if (storedGestures != null) defaultGestures() + storedGestures else defaultGestures()
        )
    }

    private inline fun <reified E : Enum<E>> JSONObject.enumOr(key: String, default: E): E =
        runCatching { enumValueOf<E>(getString(key)) }.getOrDefault(default)
}
