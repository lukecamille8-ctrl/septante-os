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

class SeptanteDeveloperToolsTest {
    @Test
    fun `sql format breaks major clauses onto separate lines`() {
        val result = SeptanteDeveloperTools.execute(
            "text-sql-format",
            "select id, name from users where active = 1 order by name",
        )
        assertEquals(
            "select id, name\nfrom users\nwhere active = 1\norder by name",
            result,
        )
    }

    @Test
    fun `sql format preserves string literals and comments and rejects non-sql`() {
        val result = SeptanteDeveloperTools.execute(
            "text-sql-format",
            "select 'from where' as label -- keep clause words inside\nfrom dual",
        ).orEmpty()
        assertTrue(result.contains("'from where'"))
        assertTrue(result.contains("-- keep clause words inside"))
        assertNull(SeptanteDeveloperTools.execute("text-sql-format", "just a sentence"))
        assertNull(SeptanteDeveloperTools.execute("text-sql-format", "select 'unterminated"))
    }

    @Test
    fun `log format aligns timestamps and levels from iso and logcat lines`() {
        val result = SeptanteDeveloperTools.execute(
            "text-log-format",
            "2026-12-04T10:00:00Z INFO started\n" +
                "2026-12-04T10:00:01.500Z WARNING slow request\n" +
                "12-04 10:00:02.100 E/ActivityManager(1234): crash loop",
        ).orEmpty()
        val lines = result.lines()
        assertEquals(3, lines.size)
        assertTrue(lines[0].contains("INFO"))
        assertTrue(lines[1].contains("WARN"))
        assertTrue(lines[2].contains("ERROR"))
        assertTrue(lines[2].contains("crash loop"))
        assertNull(SeptanteDeveloperTools.execute("text-log-format", "no timestamps here"))
    }

    @Test
    fun `stack trace summary counts frames causes and app frames`() {
        val result = SeptanteDeveloperTools.execute(
            "text-stack-trace",
            """
            java.lang.IllegalStateException: boom
            	at dev.patrickgold.florisboard.ime.septante.SeptanteRuntime.execute(SeptanteRuntime.kt:151)
            	at com.example.Other.call(Other.kt:3)
            Caused by: java.io.IOException: disk full
            	at java.io.FileInputStream.read(Native Method)
            """.trimIndent(),
        ).orEmpty()
        assertTrue(result.contains("java.lang.IllegalStateException: boom"))
        assertTrue(result.contains("Caused by: 1 chained cause(s)"))
        assertTrue(result.contains("Frames: 3 (1 in this app, 2 elsewhere)"))
        assertTrue(result.contains("Static frame summary only"))
        assertNull(SeptanteDeveloperTools.execute("text-stack-trace", "nothing to see"))
    }

    @Test
    fun `shell safety scan reports findings and states clean results honestly`() {
        val dirty = SeptanteDeveloperTools.execute("text-shell-safety", "sudo rm -rf /var").orEmpty()
        assertTrue(dirty.contains("Findings: 2"))
        assertTrue(dirty.contains("privilege escalation via sudo"))
        assertTrue(dirty.contains("recursive delete"))
        assertTrue(dirty.contains("nothing executed"))
        val clean = SeptanteDeveloperTools.execute("text-shell-safety", "ls -la /tmp").orEmpty()
        assertTrue(clean.contains("No listed dangerous patterns matched"))
        assertTrue(clean.contains("does not prove the command is safe"))
        assertNull(SeptanteDeveloperTools.execute("text-shell-safety", "   "))
    }

    @Test
    fun `sql injection scan flags concatenation and states heuristic limits`() {
        val dirty = SeptanteDeveloperTools.execute(
            "text-sql-injection",
            """String q = "SELECT * FROM t WHERE id = '" + userId + "'";""",
        ).orEmpty()
        assertTrue(dirty.contains("string-concatenated SQL"))
        assertTrue(dirty.contains("Findings: 1"))
        val clean = SeptanteDeveloperTools.execute(
            "text-sql-injection",
            "SELECT * FROM t WHERE id = ?",
        ).orEmpty()
        assertTrue(clean.contains("No listed injection patterns matched"))
        assertTrue(clean.contains("not a security guarantee"))
        assertNull(SeptanteDeveloperTools.execute("text-sql-injection", ""))
    }

    @Test
    fun `developer tools expose usage hints and reject unknown ids`() {
        assertTrue(SeptanteDeveloperTools.usage("text-sql-format").orEmpty().contains("single SQL statement"))
        assertTrue(SeptanteDeveloperTools.usage("text-stack-trace").orEmpty().contains("stack trace"))
        assertNull(SeptanteDeveloperTools.usage("text-analyze"))
        assertNull(SeptanteDeveloperTools.execute("unknown-tool", "text"))
    }

    @Test
    fun `developer tools dispatch through the shared text tool entry point`() {
        assertTrue(
            SeptanteLocalTextTools.execute("text-sql-format", "select 1 from dual")
                .orEmpty().contains("select 1"),
        )
        assertTrue(
            SeptanteLocalTextTools.execute("text-shell-safety", "sudo reboot")
                .orEmpty().contains("sudo"),
        )
        assertTrue(SeptanteLocalTextTools.usage("text-log-format").orEmpty().contains("Usage:"))
        assertFalse(SeptanteLocalTextTools.usage("text-not-real").orEmpty().isNotBlank())
    }
}
