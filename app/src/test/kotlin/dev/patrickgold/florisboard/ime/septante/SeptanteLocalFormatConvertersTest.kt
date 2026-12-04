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
        assertNull(SeptanteLocalFormatConverters.execute("color-convert", "rgb(256,0,0)"))
        assertNull(SeptanteLocalFormatConverters.execute("color-convert", "#12"))
    }
}
