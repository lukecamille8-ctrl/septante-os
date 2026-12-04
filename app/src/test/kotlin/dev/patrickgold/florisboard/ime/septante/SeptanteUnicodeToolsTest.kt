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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeptanteUnicodeToolsTest {
    @Test
    fun `inspector identifies code points including supplementary characters`() {
        val result = SeptanteUnicodeTools.execute("text-unicode-inspect", "A😀\u200B")
        assertTrue(result.orEmpty().contains("Code points: 3"))
        assertTrue(result.orEmpty().contains("U+1F600"))
        assertTrue(result.orEmpty().contains("ZERO WIDTH SPACE"))
    }

    @Test
    fun `invisible viewer reveals bidi and zero-width controls without changing source`() {
        val source = "safe\u200B\u202Etext"
        val result = SeptanteUnicodeTools.execute("text-invisible-view", source)
        assertTrue(result.orEmpty().contains("Invisible/control characters: 2"))
        assertTrue(result.orEmpty().contains("Bidirectional controls: 1"))
        assertTrue(result.orEmpty().contains("safe<ZERO WIDTH SPACE><U+202E>text"))
        assertTrue(source.contains('\u202E'))
    }

    @Test
    fun `unicode previews are bounded and unknown actions return null`() {
        val result = SeptanteUnicodeTools.execute("text-unicode-inspect", "x".repeat(300))
        assertTrue(result.orEmpty().contains("Showing first 256 of 300 code points"))
        assertNull(SeptanteUnicodeTools.execute("unknown", "text"))
    }
}
