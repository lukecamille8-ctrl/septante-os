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

class SeptanteTransformationsTest {
    @Test
    fun `calculator follows precedence and parentheses`() {
        assertEquals("14", SeptanteTransformations.calculate("2 + 3 * 4"))
        assertEquals("20", SeptanteTransformations.calculate("(2 + 3) * 4"))
        assertEquals("2.5", SeptanteTransformations.calculate("5 / 2"))
    }

    @Test
    fun `calculator percentage helpers support of and change expressions`() {
        assertEquals("10", SeptanteTransformations.calculate("20% of 50"))
        assertEquals("3.125", SeptanteTransformations.calculate("12.5% of (10 + 15)"))
        assertEquals("20", SeptanteTransformations.calculatePercentageChange("from 50 to 60"))
        assertEquals("-20", SeptanteTransformations.calculatePercentageChange("from 50 to 40"))
        assertNull(SeptanteTransformations.calculatePercentageChange("from 0 to 10"))
        assertNull(SeptanteTransformations.calculatePercentageChange("50 to 60"))
    }

    @Test
    fun `calculator rejects unsafe and incomplete input`() {
        assertNull(SeptanteTransformations.calculate("alert('x')"))
        assertNull(SeptanteTransformations.calculate("10 / 0"))
        assertNull(SeptanteTransformations.calculate("(2 + 3"))
    }

    @Test
    fun `text transformations are deterministic`() {
        assertEquals("HELLO", SeptanteTransformations.transform("Hello", SeptanteOperationKind.UPPERCASE))
        assertEquals("hello", SeptanteTransformations.transform("Hello", SeptanteOperationKind.LOWERCASE))
        assertEquals("Hello", SeptanteTransformations.transform("  Hello  ", SeptanteOperationKind.TRIM))
    }

    @Test
    fun `structured text transformations work locally`() {
        assertEquals("Hello World", SeptanteTransformations.transform("hello world", SeptanteOperationKind.TITLE_CASE))
        assertEquals("Hello world. This is septante.", SeptanteTransformations.transform(
            "hello world. THIS is SEPTANTE.",
            SeptanteOperationKind.SENTENCE_CASE,
        ))
        assertEquals("• First\n• Second", SeptanteTransformations.transform(
            "First\nSecond",
            SeptanteOperationKind.TO_BULLETS,
        ))
        assertEquals("Hello world", SeptanteTransformations.transform(
            "Hello\nworld",
            SeptanteOperationKind.REMOVE_LINE_BREAKS,
        ))
        assertEquals("A B C", SeptanteTransformations.transform(
            " \tA\u00A0\r\n B   C ",
            SeptanteOperationKind.REMOVE_LINE_BREAKS,
        ))
    }

    @Test
    fun `advanced local math supports powers functions and constants`() {
        assertEquals("9", SeptanteTransformations.calculate("3^2"))
        assertEquals("3", SeptanteTransformations.calculate("sqrt(9)"))
        assertEquals("3.14159", SeptanteTransformations.calculate("pi")!!.substring(0, 7))
        assertEquals("2", SeptanteTransformations.calculate("abs(-2)"))
    }
}
