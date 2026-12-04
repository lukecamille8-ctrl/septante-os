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

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeptanteActionCatalogTest {
    @Test
    fun `catalog search finds category and provider state`() {
        assertTrue(SeptanteActionCatalog.search("music").any { it.id == "music-search" })
        assertTrue(SeptanteActionCatalog.search("maps").any { it.id == "maps-search" })
        assertTrue(SeptanteActionCatalog.search("image").any {
            it.availability == SeptanteActionAvailability.PROVIDER_REQUIRED
        })
        assertTrue(SeptanteActionCatalog.search("emoji").any { it.id == "emoji-picker" })
        assertTrue(SeptanteActionCatalog.search("gif").any {
            it.availability == SeptanteActionAvailability.PROVIDER_REQUIRED
        })
        assertTrue(SeptanteActionCatalog.search("sticker").any {
            it.availability == SeptanteActionAvailability.PROVIDER_REQUIRED
        })
        assertTrue(SeptanteActionCatalog.search("math").any { it.id == "math-calculate" })
        assertTrue(SeptanteActionCatalog.search("percentage change").any { it.id == "math-percent-change" })
        assertTrue(SeptanteActionCatalog.search("whitespace").any { it.id == "text-whitespace-cleanup" })
        assertTrue(SeptanteActionCatalog.search("word count").any { it.id == "text-word-count" })
        assertTrue(SeptanteActionCatalog.search("character count").any { it.id == "text-character-count" })
        assertTrue(SeptanteActionCatalog.search("json format").any { it.id == "text-json-format" })
        assertTrue(SeptanteActionCatalog.search("sha256").any { it.id == "text-sha256" })
        assertTrue(SeptanteActionCatalog.search("length conversion").any { it.id == "unit-length" })
        assertTrue(SeptanteActionCatalog.search("tip").any { it.id == "finance-tip" })
        assertTrue(SeptanteActionCatalog.search("time zone").any { it.id == "text-time-zone" })
        assertTrue(SeptanteActionCatalog.search("file size").any { it.id == "file-size-convert" })
        assertTrue(SeptanteActionCatalog.search("csv table").any { it.id == "text-csv-table" })
        assertTrue(SeptanteActionCatalog.search("xml format").any { it.id == "text-xml-format" })
        assertTrue(SeptanteActionCatalog.search("unicode invisible").any { it.id == "text-invisible-view" })
        assertTrue(SeptanteActionCatalog.search("redact secret").any { it.id == "text-redact-secrets" })
        assertTrue(SeptanteActionCatalog.search("cron").any { it.id == "text-cron" })
        assertTrue(SeptanteActionCatalog.search("dpi").any { it.id == "unit-dpi" })
        assertTrue(SeptanteActionCatalog.search("diff").any { it.id == "text-diff" })
        assertTrue(SeptanteActionCatalog.search("locale sort").any { it.id == "text-locale-sort" })
        assertTrue(SeptanteActionCatalog.search("duration").any { it.id == "text-duration" })
        assertTrue(SeptanteActionCatalog.search("loan amortization").any { it.id == "finance-loan" })
        assertTrue(SeptanteActionCatalog.search("sql format").any { it.id == "text-sql-format" })
        assertTrue(SeptanteActionCatalog.search("stack trace").any { it.id == "text-stack-trace" })
        assertTrue(SeptanteActionCatalog.search("shell safety").any { it.id == "text-shell-safety" })
        assertTrue(SeptanteActionCatalog.search("address format").any { it.id == "text-address-format" })
        assertTrue(SeptanteActionCatalog.search("markdown table").any { it.id == "text-md-preview" })
        assertTrue(SeptanteActionCatalog.search("contrast preview").any { it.id == "color-preview" })
        assertFalse(SeptanteActionCatalog.search("not-a-real-action").isNotEmpty())
    }

    @Test
    fun `search is case insensitive in locales with special casing rules`() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertTrue(SeptanteActionCatalog.search("STICKER").any { it.id == "sticker-picker" })
        } finally {
            Locale.setDefault(previousLocale)
        }
    }
}
