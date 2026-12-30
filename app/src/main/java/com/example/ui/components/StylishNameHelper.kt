package com.example.ui.components

const val MAX_DISPLAY_NAME_CODEPOINTS = 40

/**
 * Decorative symbol chips for the Stylish Name Designer.
 */
val DECORATIVE_NAME_SYMBOLS: List<String> = listOf(
    "꧁", "꧂", "亗", "么", "『", "』", "♛", "⚡", "★", "❖", "•"
)

/**
 * One-tap fancy stylized name templates.
 * Applies decorative framing around the user's base text cleanly without stripping Unicode.
 */
data class FancyNameTemplate(
    val id: String,
    val label: String,
    val prefix: String,
    val suffix: String,
    val sample: String
)

val FANCY_NAME_TEMPLATES: List<FancyNameTemplate> = listOf(
    FancyNameTemplate("royal", "Royal", "꧁༒☬", "☬༒꧂", "꧁༒☬KING☬༒꧂"),
    FancyNameTemplate("silent", "Silent", "亗『", "』么", "亗『Sɪʟᴇɴᴛ』么"),
    FancyNameTemplate("star", "Star", "★彡[", "]彡★", "★彡[Kɪɴɢ]彡★"),
    FancyNameTemplate("crown", "Crown", "♛ ", " ♛", "♛ BOSS ♛"),
    FancyNameTemplate("bolt", "Bolt", "⚡『", "』⚡", "⚡『PRO』⚡"),
    FancyNameTemplate("diamond", "Diamond", "❖ ", " ❖", "❖ VIP ❖")
)

/**
 * Clamps a string by Unicode code points (up to [maxCodePoints]) WITHOUT stripping any
 * symbols, crowns, brackets, emojis, or stylized Unicode fonts, and WITHOUT splitting
 * UTF-16 surrogate pairs.
 */
fun clampUnicodeCodePoints(raw: String, maxCodePoints: Int = MAX_DISPLAY_NAME_CODEPOINTS): String {
    if (raw.isEmpty() || maxCodePoints <= 0) return ""
    val cpCount = raw.codePointCount(0, raw.length)
    if (cpCount <= maxCodePoints) return raw
    val endOffset = raw.offsetByCodePoints(0, maxCodePoints)
    return raw.substring(0, endOffset)
}

fun unicodeCodePointLength(raw: String): Int =
    if (raw.isEmpty()) 0 else raw.codePointCount(0, raw.length)

/**
 * Strips known template framing when switching between templates so repeated taps
 * swap styles cleanly instead of stacking infinite brackets.
 */
fun extractCoreNameForTemplate(raw: String): String {
    var core = raw.trim()
    FANCY_NAME_TEMPLATES.forEach { tpl ->
        if (core.startsWith(tpl.prefix) && core.endsWith(tpl.suffix) && core.length > tpl.prefix.length + tpl.suffix.length) {
            core = core.removePrefix(tpl.prefix).removeSuffix(tpl.suffix).trim()
        }
    }
    return core.ifBlank { "KING" }
}

/**
 * Surrogate-pair-safe initials derivation for stylized Unicode names.
 * Prefers the first 2 ASCII/Unicode letters or digits when available; otherwise safely
 * returns the first 2 complete Unicode code points so surrogate pairs are never split.
 */
fun deriveSafeUnicodeInitials(name: String): String {
    val cleaned = name.trim()
    if (cleaned.isEmpty()) return "VC"
    val alnumCodePoints = mutableListOf<Int>()
    val allCodePoints = mutableListOf<Int>()
    var i = 0
    while (i < cleaned.length) {
        val cp = cleaned.codePointAt(i)
        if (!Character.isWhitespace(cp)) {
            allCodePoints += cp
            if (Character.isLetterOrDigit(cp)) {
                alnumCodePoints += cp
            }
        }
        i += Character.charCount(cp)
    }
    val chosen = when {
        alnumCodePoints.size >= 2 -> alnumCodePoints.take(2)
        alnumCodePoints.size == 1 -> alnumCodePoints
        allCodePoints.size >= 2 -> allCodePoints.take(2)
        allCodePoints.size == 1 -> allCodePoints
        else -> return "VC"
    }
    val sb = StringBuilder()
    chosen.forEach { cp ->
        if (cp in 'a'.code..'z'.code || cp in 'A'.code..'Z'.code) {
            sb.append(Character.toUpperCase(cp).toChar())
        } else {
            sb.appendCodePoint(cp)
        }
    }
    return sb.toString().ifBlank { "VC" }
}
