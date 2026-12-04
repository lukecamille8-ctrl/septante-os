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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeptanteOperationTest {
    @Test
    fun `undo requires unchanged result and adjacent context`() {
        val operation = SeptanteOperation.capture(
            start = 10,
            end = 13,
            originalText = "cat",
            replacementText = "dog",
            textBeforeSelection = "before ",
            textAfterSelection = " after",
        )

        assertTrue(operation.matchesCurrentText("dog", "before ", " after"))
        assertFalse(operation.matchesCurrentText("fox", "before ", " after"))
        assertFalse(operation.matchesCurrentText("dog", "changed ", " after"))
        assertFalse(operation.matchesCurrentText("dog", "before ", " changed"))
    }

    @Test
    fun `undo keeps only a bounded editor context snapshot`() {
        val before = "x".repeat(64)
        val after = "y".repeat(64)
        val operation = SeptanteOperation.capture(0, 0, "", "result", before, after)

        assertTrue(operation.matchesCurrentText("result", before, after))
        assertFalse(operation.matchesCurrentText("result", before.dropLast(1) + "z", after))
    }
}
