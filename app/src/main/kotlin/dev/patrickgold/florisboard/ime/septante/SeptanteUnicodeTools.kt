/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.septante

import java.lang.reflect.Method
import java.util.Locale

object SeptanteUnicodeTools {
    private const val MAX_DISPLAYED_CODE_POINTS = 256
    private val bidiControls = setOf(0x061C, 0x200E, 0x200F) + (0x202A..0x202E) + (0x2066..0x2069)
    private val namedInvisible = mapOf(
        0x00AD to "SOFT HYPHEN",
        0x200B to "ZERO WIDTH SPACE",
        0x200C to "ZERO WIDTH NON-JOINER",
        0x200D to "ZERO WIDTH JOINER",
        0x2060 to "WORD JOINER",
        0xFEFF to "BYTE ORDER MARK",
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-unicode-inspect" -> inspect(source)
        "text-invisible-view" -> revealInvisible(source)
        else -> null
    }

    private fun inspect(source: String): String {
        val total = source.codePointCount(0, source.length)
        if (total == 0) return "No characters"
        val entries = mutableListOf<String>()
        var index = 0
        var shown = 0
        while (index < source.length && shown < MAX_DISPLAYED_CODE_POINTS) {
            val codePoint = source.codePointAt(index)
            val label = labelFor(codePoint)
            entries += "U+${codePoint.toString(16).uppercase(Locale.ROOT).padStart(4, '0')} $label"
            index += Character.charCount(codePoint)
            shown++
        }
        val truncated = if (shown < total) "\nShowing first $shown of $total code points" else ""
        return "Code points: $total\n${entries.joinToString("\n")}$truncated"
    }

    private fun revealInvisible(source: String): String {
        val total = source.codePointCount(0, source.length)
        val limit = minOf(total, MAX_DISPLAYED_CODE_POINTS)
        val preview = StringBuilder()
        var index = 0
        var shown = 0
        var bidiCount = 0
        var invisibleCount = 0
        while (index < source.length && shown < limit) {
            val codePoint = source.codePointAt(index)
            if (codePoint in bidiControls) bidiCount++
            val invisibleLabel = invisibleLabel(codePoint)
            if (invisibleLabel != null) {
                preview.append('<').append(invisibleLabel).append('>')
                invisibleCount++
            } else {
                preview.appendCodePoint(codePoint)
            }
            index += Character.charCount(codePoint)
            shown++
        }
        val truncation = if (shown < total) "\n[truncated: showing $shown of $total code points]" else ""
        return "Invisible/control characters: $invisibleCount\nBidirectional controls: $bidiCount\n" +
            "Visible preview: $preview$truncation\nThis is a display aid, not a complete spoofing analysis."
    }

    private fun labelFor(codePoint: Int): String =
        namedInvisible[codePoint]
            ?: when (codePoint) {
                '\n'.code -> "LINE FEED"
                '\r'.code -> "CARRIAGE RETURN"
                '\t'.code -> "CHARACTER TABULATION"
                ' '.code -> "SPACE"
                else -> unicodeName(codePoint) ?: "UNNAMED CHARACTER"
            }

    private fun unicodeName(codePoint: Int): String? {
        val icu = invokeName(icuName, codePoint)
        if (!icu.isNullOrBlank()) return icu
        return invokeName(javaName, codePoint)
    }

    private fun invokeName(method: Method?, codePoint: Int): String? = try {
        method?.invoke(null, codePoint) as? String
    } catch (_: Throwable) {
        null
    }

    private val icuName: Method? = nameMethod("android.icu.lang.UCharacter")
    private val javaName: Method? = nameMethod("java.lang.Character")

    private fun nameMethod(className: String): Method? = try {
        Class.forName(className).getMethod("getName", Int::class.javaPrimitiveType)
    } catch (_: Throwable) {
        null
    }

    private fun invisibleLabel(codePoint: Int): String? =
        namedInvisible[codePoint]
            ?: when (codePoint) {
                '\n'.code -> "LF"
                '\r'.code -> "CR"
                '\t'.code -> "TAB"
                else -> if (Character.getType(codePoint) == Character.FORMAT.toInt() ||
                    Character.isISOControl(codePoint)) {
                    "U+${codePoint.toString(16).uppercase(Locale.ROOT).padStart(4, '0')}"
                } else {
                    null
                }
            }
}
