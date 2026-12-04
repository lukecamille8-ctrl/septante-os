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

class SeptanteSavedResultsTest {
    @Test
    fun `save moves a duplicate to the front and preserves recency`() {
        assertEquals(
            listOf("two", "one", "three"),
            SeptanteSavedResults.save(listOf("one", "two", "three"), "two"),
        )
    }

    @Test
    fun `save caps history and rejects blank or oversized entries`() {
        val existing = (1..SeptanteSavedResults.MAX_RESULTS).map { "item $it" }
        val updated = SeptanteSavedResults.save(existing, "new result")
        assertEquals(SeptanteSavedResults.MAX_RESULTS, updated.size)
        assertEquals("new result", updated.first())
        assertEquals(existing.dropLast(1), updated.drop(1))

        assertEquals(existing, SeptanteSavedResults.save(existing, "  "))
        assertEquals(
            existing,
            SeptanteSavedResults.save(existing, "x".repeat(SeptanteSavedResults.MAX_RESULT_LENGTH + 1)),
        )
        val maximumLengthResult = "x".repeat(SeptanteSavedResults.MAX_RESULT_LENGTH)
        assertEquals(
            listOf(maximumLengthResult),
            SeptanteSavedResults.save(emptyList(), maximumLengthResult),
        )
    }

    @Test
    fun `remove deletes only the selected entry and normalization de-duplicates`() {
        val saved = SeptanteSavedResults.normalize(listOf("first", "first", "", "second"))
        assertEquals(listOf("first", "second"), saved)
        assertEquals(listOf("first"), SeptanteSavedResults.remove(saved, "second"))
        assertEquals(saved, SeptanteSavedResults.remove(saved, "missing"))
    }
}
