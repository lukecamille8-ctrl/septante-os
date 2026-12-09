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

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object SeptanteLocalFormatConverters {
    private val sizeUnits = mapOf(
        "b" to BigDecimal.ONE,
        "byte" to BigDecimal.ONE,
        "bytes" to BigDecimal.ONE,
        "kb" to "1000".toBigDecimal(),
        "mb" to "1000000".toBigDecimal(),
        "gb" to "1000000000".toBigDecimal(),
        "tb" to "1000000000000".toBigDecimal(),
        "kib" to "1024".toBigDecimal(),
        "mib" to "1048576".toBigDecimal(),
        "gib" to "1073741824".toBigDecimal(),
        "tib" to "1099511627776".toBigDecimal(),
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "file-size-convert" -> convertFileSize(source)
        "color-convert" -> convertColor(source)
        "color-preview" -> previewColor(source)
        else -> null
    }

    fun usage(actionId: String): String? = when (actionId) {
        "file-size-convert" -> "Usage: <value> <unit> to <unit>, e.g. 1.5 GiB to MiB"
        "color-convert" -> "Usage: a hex color like #ff0000 (or #f00) or rgb(255, 0, 0)"
        "color-preview" -> "Usage: a hex color like #336699 or rgb(51, 102, 153) for a contrast preview"
        else -> null
    }

    private fun convertFileSize(source: String): String? {
        val match = Regex("""^\s*([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*([a-z]+)\s+to\s+([a-z]+)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val fromName = match.groupValues[2].lowercase(Locale.ROOT)
        val toName = match.groupValues[3].lowercase(Locale.ROOT)
        val from = sizeUnits[fromName] ?: return null
        val to = sizeUnits[toName] ?: return null
        val value = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val converted = value.multiply(from).divide(to, 8, RoundingMode.HALF_UP)
        return "${format(value)} $fromName = ${format(converted)} $toName"
    }

    private fun parseColor(source: String): Triple<Int, Int, Int>? {
        val hexMatch = Regex("""^\s*#?([0-9a-f]{3}|[0-9a-f]{6})\s*$""", RegexOption.IGNORE_CASE).matchEntire(source)
        val rgbMatch = Regex(
            """^\s*rgb\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(source)
        if (hexMatch != null) {
            val digits = hexMatch.groupValues[1]
            val expanded = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
            val color = expanded.toLongOrNull(16)?.toInt() ?: return null
            return Triple(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF)
        }
        if (rgbMatch != null) {
            val red = rgbMatch.groupValues[1].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val green = rgbMatch.groupValues[2].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val blue = rgbMatch.groupValues[3].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            return Triple(red, green, blue)
        }
        return null
    }

    private fun convertColor(source: String): String? {
        val (red, green, blue) = parseColor(source) ?: return null
        val (hue, saturation, lightness) = rgbToHsl(red, green, blue)
        val hex = String.format(Locale.ROOT, "%02X%02X%02X", red, green, blue)
        return "HEX: #$hex\nRGB: $red, $green, $blue\nHSL: ${format(hue)}°, ${format(saturation)}%, ${format(lightness)}%"
    }

    private fun previewColor(source: String): String? {
        val (red, green, blue) = parseColor(source) ?: return null
        val (hue, saturation, lightness) = rgbToHsl(red, green, blue)
        val hex = String.format(Locale.ROOT, "%02X%02X%02X", red, green, blue)
        val luminance = relativeLuminance(red, green, blue)
        val vsWhite = 1.05 / (luminance + 0.05)
        val vsBlack = (luminance + 0.05) / 0.05
        val bestIsBlack = vsBlack >= vsWhite
        val bestRatio = if (bestIsBlack) vsBlack else vsWhite
        val bestName = if (bestIsBlack) "black" else "white"
        return buildString {
            append("HEX: #$hex\n")
            append("RGB: $red, $green, $blue\n")
            append("HSL: ${format(hue)}°, ${format(saturation)}%, ${format(lightness)}%\n")
            append("Relative luminance: ${"%.4f".format(Locale.ROOT, luminance)}\n")
            append("Contrast vs white text: ${"%.2f".format(Locale.ROOT, vsWhite)}:1 (${contrastVerdict(vsWhite)})\n")
            append("Contrast vs black text: ${"%.2f".format(Locale.ROOT, vsBlack)}:1 (${contrastVerdict(vsBlack)})\n")
            append("Best text color here: $bestName (" + "%.2f".format(Locale.ROOT, bestRatio) + ":1)\n")
            append("Text-only preview: no color swatch is rendered; ratios use the WCAG relative luminance formula.")
        }
    }

    private fun contrastVerdict(ratio: Double): String = when {
        ratio >= 7.0 -> "passes AAA normal text"
        ratio >= 4.5 -> "passes AA normal text"
        ratio >= 3.0 -> "passes AA large text only"
        else -> "fails AA"
    }

    private fun relativeLuminance(red: Int, green: Int, blue: Int): Double {
        fun channel(value: Int): Double {
            val c = value / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
    }

    private fun rgbToHsl(red: Int, green: Int, blue: Int): Triple<BigDecimal, BigDecimal, BigDecimal> {
        val r = red / 255.0
        val g = green / 255.0
        val b = blue / 255.0
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val lightness = (max + min) / 2.0
        val saturation = if (delta == 0.0) 0.0 else delta / (1.0 - kotlin.math.abs(2.0 * lightness - 1.0))
        val hue = when {
            delta == 0.0 -> 0.0
            max == r -> 60.0 * (((g - b) / delta) % 6.0)
            max == g -> 60.0 * ((b - r) / delta + 2.0)
            else -> 60.0 * ((r - g) / delta + 4.0)
        }.let { if (it < 0.0) it + 360.0 else it }
        return Triple(
            BigDecimal.valueOf(hue).setScale(1, RoundingMode.HALF_UP),
            BigDecimal.valueOf(saturation * 100.0).setScale(1, RoundingMode.HALF_UP),
            BigDecimal.valueOf(lightness * 100.0).setScale(1, RoundingMode.HALF_UP),
        )
    }

    private fun format(value: BigDecimal): String {
        val normalized = value.stripTrailingZeros()
        return if (normalized.scale() < 0) normalized.setScale(0).toPlainString() else normalized.toPlainString()
    }
}
