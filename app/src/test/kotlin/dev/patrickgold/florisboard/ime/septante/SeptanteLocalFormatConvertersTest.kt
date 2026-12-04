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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeptanteLocalFormatConvertersTest {
    @Test
    fun `file size conversion supports SI and binary units`() {
        assertEquals("1 kb = 1000 b", SeptanteLocalFormatConverters.execute("file-size-convert", "1 KB to B"))
        assertEquals("1 mib = 1.048576 mb", SeptanteLocalFormatConverters.execute("file-size-convert", "1 MiB to MB"))
        assertEquals("1.5 gib = 1536 mib", SeptanteLocalFormatConverters.execute("file-size-convert", "1.5 GiB to MiB"))
        assertNull(SeptanteLocalFormatConverters.execute("file-size-convert", "-1 GB to MB"))
        assertNull(SeptanteLocalFormatConverters.execute("file-size-convert", "1 GB to unknown"))
    }

    @Test
    fun `color conversion maps rgb and hex to equivalent representations`() {
        val expected = "HEX: #FF0000\nRGB: 255, 0, 0\nHSL: 0°, 100%, 50%"
        assertEquals(expected, SeptanteLocalFormatConverters.execute("color-convert", "#ff0000"))
        assertEquals(expected, SeptanteLocalFormatConverters.execute("color-convert", "rgb(255, 0, 0)"))
        assertEquals(expected, SeptanteLocalFormatConverters.execute("color-convert", "#f00"))
        assertNull(SeptanteLocalFormatConverters.execute("color-convert", "rgb(256,0,0)"))
        assertNull(SeptanteLocalFormatConverters.execute("color-convert", "#12"))
    }

    @Test
    fun `color preview reports luminance contrast and honest text only limits`() {
        assertEquals(
            "HEX: #FF0000\nRGB: 255, 0, 0\nHSL: 0°, 100%, 50%\n" +
                "Relative luminance: 0.2126\n" +
                "Contrast vs white text: 4.00:1 (passes AA large text only)\n" +
                "Contrast vs black text: 5.25:1 (passes AA normal text)\n" +
                "Best text color here: black (5.25:1)\n" +
                "Text-only preview: no color swatch is rendered; ratios use the WCAG relative luminance formula.",
            SeptanteLocalFormatConverters.execute("color-preview", "#ff0000"),
        )
        val black = SeptanteLocalFormatConverters.execute("color-preview", "#000000").orEmpty()
        assertTrue(black.contains("Relative luminance: 0.0000"))
        assertTrue(black.contains("Contrast vs white text: 21.00:1 (passes AAA normal text)"))
        assertTrue(black.contains("Best text color here: white (21.00:1)"))
        val white = SeptanteLocalFormatConverters.execute("color-preview", "rgb(255, 255, 255)").orEmpty()
        assertTrue(white.contains("Relative luminance: 1.0000"))
        assertTrue(white.contains("Best text color here: black (21.00:1)"))
        assertEquals(
            SeptanteLocalFormatConverters.execute("color-preview", "#f00"),
            SeptanteLocalFormatConverters.execute("color-preview", "#ff0000"),
        )
        assertNull(SeptanteLocalFormatConverters.execute("color-preview", "#12"))
        assertNull(SeptanteLocalFormatConverters.execute("color-preview", "not a color"))
        assertTrue(SeptanteLocalFormatConverters.usage("color-preview").orEmpty().contains("hex color"))
        assertTrue(SeptanteLocalTextTools.usage("color-preview").orEmpty().contains("Usage:"))
        assertTrue(
            SeptanteLocalTextTools.execute("color-preview", "#000")
                .orEmpty().contains("Best text color here: white"),
        )
    }
}
