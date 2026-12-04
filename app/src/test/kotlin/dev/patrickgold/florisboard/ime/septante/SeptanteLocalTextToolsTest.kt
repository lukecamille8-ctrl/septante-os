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

class SeptanteLocalTextToolsTest {
    @Test
    fun `text statistics include words code points lines sentences paragraphs and bytes`() {
        val result = SeptanteLocalTextTools.execute("text-analyze", "Hi 😀.\n\nCafe\u0301!")
        assertTrue(result.orEmpty().contains("Words: 2"))
        assertTrue(result.orEmpty().contains("Characters (Unicode code points): 13"))
        assertTrue(result.orEmpty().contains("Lines: 3"))
        assertTrue(result.orEmpty().contains("Sentences (heuristic): 2"))
        assertTrue(result.orEmpty().contains("Paragraphs: 2"))
        assertTrue(result.orEmpty().contains("UTF-8 bytes: 17"))
    }

    @Test
    fun `line and word deduplication preserve first-seen order`() {
        assertEquals("b\na", SeptanteLocalTextTools.execute("text-deduplicate-lines", "b\na\nb"))
        assertEquals("a\nb\nc", SeptanteLocalTextTools.execute("text-sort-lines", "b\nc\na"))
        assertEquals("c\nb\na", SeptanteLocalTextTools.execute("text-sort-lines-desc", "b\nc\na"))
        assertEquals("a\nA", SeptanteLocalTextTools.execute("text-sort-lines-desc", "a\nA"))
        assertEquals("b\na\n", SeptanteLocalTextTools.execute("text-deduplicate-lines", "b\na\nb\n"))
        assertEquals("One two", SeptanteLocalTextTools.execute("text-deduplicate-words", "One two ONE"))
    }

    @Test
    fun `slug and markdown conversion are deterministic`() {
        assertEquals("creme-brulee", SeptanteLocalTextTools.execute("text-slug", "Crème brûlée!"))
        assertEquals(
            "Title\nLink (https://example.test)\nImage\nNext",
            SeptanteLocalTextTools.execute(
                "text-markdown-plain",
                "# Title\n[Link](https://example.test)\n![Image](image.png)\n## Next",
            ),
        )
    }

    @Test
    fun `extraction returns unique emails links and phone-like values`() {
        assertEquals("a@example.test", SeptanteLocalTextTools.execute(
            "text-extract-emails",
            "Mail a@example.test, then a@example.test",
        ))
        assertEquals("https://example.test/path", SeptanteLocalTextTools.execute(
            "text-extract-urls",
            "See https://example.test/path.",
        ))
        assertEquals("+1 (555) 123-4567", SeptanteLocalTextTools.execute(
            "text-extract-phones",
            "Call +1 (555) 123-4567 today",
        ))
    }

    @Test
    fun `json formatting validates input and markdown url cleanup keeps nontracking query`() {
        assertEquals(
            "{\n    \"ok\": true\n}",
            SeptanteLocalTextTools.execute("text-json-format", "{\"ok\":true}"),
        )
        assertNull(SeptanteLocalTextTools.execute("text-json-format", "{bad json}"))
        assertEquals(
            "https://example.test/p?a=1#section",
            SeptanteLocalTextTools.execute(
                "text-remove-tracking",
                "https://example.test/p?utm_source=news&a=1&fbclid=abc#section",
            ),
        )
        assertNull(SeptanteLocalTextTools.execute("text-remove-tracking", "javascript:alert(1)"))
    }

    @Test
    fun `encodings and digest use utf8 and reject invalid input`() {
        assertEquals("café", SeptanteLocalTextTools.execute("text-base64-decode", "Y2Fmw6k="))
        assertEquals("Y2Fmw6k=", SeptanteLocalTextTools.execute("text-base64-encode", "café"))
        assertEquals("a+b%26c", SeptanteLocalTextTools.execute("text-url-encode", "a b&c"))
        assertEquals("a b&c", SeptanteLocalTextTools.execute("text-url-decode", "a+b%26c"))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            SeptanteLocalTextTools.execute("text-sha256", "abc"),
        )
        assertNull(SeptanteLocalTextTools.execute("text-base64-decode", "not base64!"))
        assertTrue(SeptanteLocalTextTools.execute("text-uuid", "").orEmpty().matches(
            Regex("""[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"""),
        ))
    }

    @Test
    fun `tools reject unknown operations and oversized input`() {
        assertNull(SeptanteLocalTextTools.execute("not-a-tool", "text"))
        assertNull(SeptanteLocalTextTools.execute("text-analyze", "x".repeat(SeptanteTextLimits.MAX_TEXT_LENGTH + 1)))
    }
}
