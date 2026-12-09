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

class SeptanteLocalPreviewToolsTest {
    @Test
    fun `rtl isolate wraps the preview without reshaping text`() {
        val result = SeptanteLocalPreviewTools.execute("text-rtl-isolate", "שלום")
        assertTrue(result.orEmpty().contains("RTL isolate markers U+2067 and U+2069"))
        assertTrue(result.orEmpty().contains("\u2067שלום\u2069"))
        assertTrue(result.orEmpty().contains("does not reshape"))
    }

    @Test
    fun `locale case applies locale aware casing and fails closed on bad input`() {
        assertEquals(
            "İSTANBUL",
            SeptanteLocalPreviewTools.execute("text-locale-case", "tr-TR upper: istanbul"),
        )
        assertEquals(
            "Hello World-2",
            SeptanteLocalPreviewTools.execute("text-locale-case", "en-US title: hello world-2"),
        )
        assertNull(SeptanteLocalPreviewTools.execute("text-locale-case", "nonsense input"))
        assertNull(SeptanteLocalPreviewTools.execute("text-locale-case", "xx-XX upper: "))
    }

    @Test
    fun `locale number formats with platform grouping and documents dot input`() {
        val result = SeptanteLocalPreviewTools.execute("text-locale-number", "de-DE 1234.5")
        assertTrue(result.orEmpty().contains("Locale number (de-DE): 1.234,5"))
        assertTrue(result.orEmpty().contains("input decimal point is a dot"))
        assertNull(SeptanteLocalPreviewTools.execute("text-locale-number", "de-DE 1.234,5"))
    }

    @Test
    fun `locale date formats an iso date with the requested locale`() {
        val result = SeptanteLocalPreviewTools.execute("text-locale-date", "de-DE 2026-12-04")
        assertTrue(result.orEmpty().contains("Locale date (de-DE): 4 Dezember 2026"))
        assertNull(SeptanteLocalPreviewTools.execute("text-locale-date", "de-DE 2026-13-40"))
    }

    @Test
    fun `locale sort uses a collator and keeps the locale line untouched`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-locale-sort",
            "de-DE\nZebra\napfel\nBanana",
        )
        assertTrue(result.orEmpty().contains("Locale sort (de-DE):"))
        assertTrue(result.orEmpty().contains("\napfel\nBanana\nZebra"))
        assertNull(SeptanteLocalPreviewTools.execute("text-locale-sort", "xx1\nb\na"))
    }

    @Test
    fun `duration arithmetic handles clock and compact units`() {
        assertEquals(
            "Duration: 2:15:00\nClock arithmetic only. It does not handle dates or time zones.",
            SeptanteLocalPreviewTools.execute("text-duration", "1:30 + 0:45"),
        )
        assertTrue(
            SeptanteLocalPreviewTools.execute("text-duration", "2h - 30m")
                .orEmpty().startsWith("Duration: 1:30:00"),
        )
        assertNull(SeptanteLocalPreviewTools.execute("text-duration", "banana"))
        assertNull(SeptanteLocalPreviewTools.execute("text-duration", "1:99 + 0:00"))
    }

    @Test
    fun `line diff is bounded and fails closed without a separator`() {
        assertEquals(
            "Line diff preview. This is not a word, formatting, or document diff.\n" +
                "  a\n- b\n+ c",
            SeptanteLocalPreviewTools.execute("text-diff", "a\nb\n---\na\nc"),
        )
        assertNull(SeptanteLocalPreviewTools.execute("text-diff", "no separator here"))
        assertNull(
            SeptanteLocalPreviewTools.execute(
                "text-diff",
                (1..121).joinToString("\n") { "line $it" } + "\n---\nafter",
            ),
        )
    }

    @Test
    fun `secret redaction removes listed patterns and reports a count`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-redact-secrets",
            "AKIAABCDEFGH12345678 token=xyz",
        ).orEmpty()
        assertTrue(result.contains("Redacted secret-like patterns: 2"))
        assertTrue(result.contains("[REDACTED]"))
        assertFalse(result.contains("AKIAABCDEFGH12345678"))
        assertFalse(result.contains("token=xyz"))
        assertTrue(result.contains("Pattern list only"))
    }

    @Test
    fun `json redaction walks listed keys only and rejects invalid json`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-redact-json",
            """{"password":"hunter2","user":"bob"}""",
        ).orEmpty()
        assertTrue(result.contains("Redacted JSON fields: 1"))
        assertTrue(result.contains("[REDACTED]"))
        assertTrue(result.contains("\"user\": \"bob\""))
        assertFalse(result.contains("hunter2"))
        assertNull(SeptanteLocalPreviewTools.execute("text-redact-json", "{oops}"))
    }

    @Test
    fun `header redaction lists sensitive names only and never reads bodies`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-redact-headers",
            "Authorization: Bearer abc123\nContent-Type: text/plain",
        ).orEmpty()
        assertTrue(result.contains("Redacted HTTP headers: 1"))
        assertTrue(result.contains("Authorization: [REDACTED]"))
        assertTrue(result.contains("Content-Type: text/plain"))
        assertTrue(result.contains("does not inspect HTTP bodies"))
    }

    @Test
    fun `regex test reports bounded matches for valid patterns`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-regex-test",
            "/foo(\\d+)/i\nfoo42 bar foo7",
        ).orEmpty()
        assertTrue(result.contains("Matches: 2"))
        assertTrue(result.contains("1: foo42 [0,5]"))
        assertTrue(result.contains("2: foo7 [10,14]"))
    }

    @Test
    fun `regex test rejects missing subjects invalid syntax and ambiguous patterns`() {
        assertNull(SeptanteLocalPreviewTools.execute("text-regex-test", "/foo/ no subject line"))
        assertNull(SeptanteLocalPreviewTools.execute("text-regex-test", "no slashes\nsubject"))
        assertNull(SeptanteLocalPreviewTools.execute("text-regex-test", "/[/\nsubject"))
        assertNull(SeptanteLocalPreviewTools.execute("text-regex-test", "/(a+)+/\naaaaaaaaaaaaaaaaaaaaaaaaaaa!"))
        assertNull(SeptanteLocalPreviewTools.execute("text-regex-test", "/(a|aa)+/\naaaaaaaaaaaaaaaaaaaaaaaaaaa!"))
        assertNull(
            SeptanteLocalPreviewTools.execute(
                "text-regex-test",
                "/a/\n" + "x".repeat(4097),
            ),
        )
    }

    @Test
    fun `cron preview lists the next five local occurrences`() {
        val result = SeptanteLocalPreviewTools.execute(
            "text-cron",
            "0 9 * * 1 from 2026-12-07T08:00",
        ).orEmpty()
        assertTrue(result.contains("Next local times after 2026-12-07T08:00"))
        assertTrue(result.contains("2026-12-07T09:00"))
        assertTrue(result.contains("2026-12-14T09:00"))
        assertTrue(result.contains("2027-01-04T09:00"))
        assertTrue(result.contains("Five-field minute schedule only"))
        assertNull(SeptanteLocalPreviewTools.execute("text-cron", "every monday"))
        assertNull(
            SeptanteLocalPreviewTools.execute("text-cron", "0 9 * * 1 from 2026-13-40T99:00"),
        )
    }

    @Test
    fun `dpi conversion covers pixel density and physical length forms`() {
        assertEquals(
            "100 px at 96 dpi = 150 px at 144 dpi",
            SeptanteLocalPreviewTools.execute("unit-dpi", "100 px 96 dpi to 144 dpi"),
        )
        assertEquals(
            "50 mm at 96 ppi = 188.9764 px",
            SeptanteLocalPreviewTools.execute("unit-dpi", "50 mm at 96 ppi"),
        )
        assertNull(SeptanteLocalPreviewTools.execute("unit-dpi", "100 px"))
        assertNull(SeptanteLocalPreviewTools.execute("unit-dpi", "100 px 0 dpi to 144 dpi"))
    }

    @Test
    fun `usage hints are exposed for syntax tools only`() {
        assertTrue(SeptanteLocalPreviewTools.usage("text-cron").orEmpty().contains("from YYYY-MM-DDTHH:MM"))
        assertTrue(SeptanteLocalPreviewTools.usage("text-regex-test").orEmpty().contains("/pattern/ims"))
        assertTrue(SeptanteLocalPreviewTools.usage("text-diff").orEmpty().contains("---"))
        assertTrue(SeptanteLocalPreviewTools.usage("unit-dpi").orEmpty().contains("dpi"))
        assertNull(SeptanteLocalPreviewTools.usage("text-analyze"))
        assertNull(SeptanteLocalPreviewTools.execute("unknown-tool", "text"))
    }

    @Test
    fun `preview tools dispatch through the shared text tool entry point`() {
        assertTrue(
            SeptanteLocalTextTools.execute("unit-dpi", "100 px 96 dpi to 144 dpi")
                .orEmpty().contains("= 150 px"),
        )
        assertTrue(
            SeptanteLocalTextTools.execute("text-redact-secrets", "token=xyz")
                .orEmpty().contains("[REDACTED]"),
        )
        assertNull(SeptanteLocalTextTools.execute("text-locale-case", "nonsense"))
        assertTrue(SeptanteLocalTextTools.usage("text-locale-case").orEmpty().contains("Usage:"))
        assertNull(SeptanteLocalTextTools.usage("text-analyze"))
    }
}
