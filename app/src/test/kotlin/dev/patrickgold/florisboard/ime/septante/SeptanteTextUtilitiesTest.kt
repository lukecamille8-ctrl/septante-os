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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeptanteTextUtilitiesTest {
    @Test
    fun `word counts treat apostrophes as internal and punctuation as boundaries`() {
        assertEquals(3, SeptanteTextAnalysis.analyze("can't stop—now")?.words)
        assertEquals(0, SeptanteTextAnalysis.analyze(" \n\t")?.words)
    }

    @Test
    fun `character counts use unicode code points including combining marks`() {
        val stats = SeptanteTextAnalysis.analyze("Hi! e\u0301 😀")
        assertEquals(2, stats?.words)
        assertEquals(8, stats?.characters)
    }

    @Test
    fun `text analysis enforces the selection limit at its exact boundary`() {
        val maximumText = "x".repeat(SeptanteTextLimits.MAX_TEXT_LENGTH)
        assertEquals(
            SeptanteTextLimits.MAX_TEXT_LENGTH,
            SeptanteTextAnalysis.analyze(maximumText)?.characters,
        )
        assertNull(SeptanteTextAnalysis.analyze(maximumText + "x"))
    }

    @Test
    fun `replacement checks reject stale originals and text beyond the operation limit`() {
        assertTrue(SeptanteTextLimits.allowsReplace("source", "source", "preview"))
        assertFalse(SeptanteTextLimits.allowsReplace("source", "stale", "preview"))

        val tooLong = "x".repeat(SeptanteTextLimits.MAX_TEXT_LENGTH + 1)
        assertFalse(SeptanteTextLimits.allowsReplace("source", "source", tooLong))
        assertFalse(SeptanteTextLimits.allowsInsert(tooLong, "preview"))
        assertTrue(SeptanteTextLimits.allowsTransform("source", "preview"))
    }
}
