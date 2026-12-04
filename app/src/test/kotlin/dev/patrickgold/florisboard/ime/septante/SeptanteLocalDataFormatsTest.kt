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

class SeptanteLocalDataFormatsTest {
    @Test
    fun `XML formatter formats valid input and rejects malformed or external entity documents`() {
        val formatted = SeptanteLocalDataFormats.execute("text-xml-format", "<root><item>one</item></root>")
        assertTrue(formatted.orEmpty().contains("<root>"))
        assertTrue(formatted.orEmpty().contains("\n  <item>one</item>"))
        assertNull(SeptanteLocalDataFormats.execute("text-xml-format", "<root>"))
        assertNull(
            SeptanteLocalDataFormats.execute(
                "text-xml-format",
                """<!DOCTYPE root [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><root>&xxe;</root>""",
            ),
        )
    }

    @Test
    fun `CSV parser supports quoted commas escaped quotes and uneven rows`() {
        assertEquals(
            "| Name | Note | City |\n| --- | --- | --- |\n| Sam | says \"hi\" | New York |\n| Jo |  | Paris |",
            SeptanteLocalDataFormats.execute(
                "text-csv-table",
                "Name,Note,City\r\nSam,\"says \"\"hi\"\"\",New York\r\nJo,,Paris",
            ),
        )
    }

    @Test
    fun `CSV parser rejects malformed quoting and preserves multiline cells`() {
        assertNull(SeptanteLocalDataFormats.execute("text-csv-table", "a,\"unclosed"))
        assertNull(SeptanteLocalDataFormats.execute("text-csv-table", "a\"b,c"))
        assertEquals(
            "| Name | Note |\n| --- | --- |\n| Sam | two<br>lines |",
            SeptanteLocalDataFormats.execute("text-csv-table", "Name,Note\nSam,\"two\nlines\""),
        )
    }

    @Test
    fun `Markdown table converts to escaped CSV and skips separator row`() {
        assertEquals(
            "Name,Note\nSam,\"a, \"\"quote\"\"\"\nJo,red|blue",
            SeptanteLocalDataFormats.execute(
                "text-table-csv",
                "| Name | Note |\n| --- | --- |\n| Sam | a, \"quote\" |\n| Jo | red\\|blue |",
            ),
        )
        assertNull(SeptanteLocalDataFormats.execute("text-table-csv", "plain text only"))
    }
}
