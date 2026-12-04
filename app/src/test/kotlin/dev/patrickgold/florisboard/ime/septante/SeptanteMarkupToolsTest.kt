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

class SeptanteMarkupToolsTest {
    @Test
    fun `address format lays out us and jp styles`() {
        val us = SeptanteMarkupTools.execute(
            "text-address-format",
            "country=US\nname=Ada Lovelace\nstreet=12 Main St\nlocality=Springfield\nregion=IL\npostal=62704",
        )
        assertEquals("Ada Lovelace\n12 Main St\nSpringfield, IL 62704", us)
        val jp = SeptanteMarkupTools.execute(
            "text-address-format",
            "country=JP\npostal=100-0001\nregion=Tokyo\nlocality=Chiyoda\nstreet=1-1\nname=Taro",
        )
        assertEquals("〒100-0001\nTokyo Chiyoda\n1-1\nTaro\nJapan", jp)
    }

    @Test
    fun `address format fails closed on missing or unsupported input`() {
        assertNull(SeptanteMarkupTools.execute("text-address-format", "name=No country"))
        assertNull(SeptanteMarkupTools.execute("text-address-format", "country=ZZ\nname=X"))
        assertNull(SeptanteMarkupTools.execute("text-address-format", "country=US"))
        assertNull(SeptanteMarkupTools.execute("text-address-format", "free form address text"))
        assertTrue(
            SeptanteMarkupTools.usage("text-address-format").orEmpty().contains("supported: US"),
        )
    }

    @Test
    fun `plain text to markdown structures paragraphs headings and lists`() {
        val result = SeptanteMarkupTools.execute(
            "text-to-markdown",
            "First paragraph line one.\ncontinued here.\n\nMy Heading\n===\n- item a\n* item b\n1) step one\n2. step two",
        )
        assertEquals(
            "First paragraph line one. continued here.\n\n# My Heading\n\n- item a\n- item b\n1. step one\n2. step two",
            result,
        )
        assertNull(SeptanteMarkupTools.execute("text-to-markdown", "   "))
    }

    @Test
    fun `markdown preview renders aligned grid and fails closed without a body`() {
        val result = SeptanteMarkupTools.execute(
            "text-md-preview",
            "| Name | Role |\n| --- | --- |\n| Ada | Eng |\n| Bo | PM |",
        ).orEmpty()
        assertEquals(
            "+------+------+\n| Name | Role |\n+------+------+\n| Ada  | Eng  |\n| Bo   | PM   |\n+------+------+",
            result,
        )
        assertNull(SeptanteMarkupTools.execute("text-md-preview", "| only header |\n| --- |"))
        assertNull(SeptanteMarkupTools.execute("text-md-preview", "no table here"))
    }

    @Test
    fun `markup tools dispatch through the shared text tool entry point`() {
        assertTrue(
            SeptanteLocalTextTools.execute("text-address-format", "country=GB\nname=Ann\nstreet=1 High St\nlocality=Leeds\npostal=LS1 1AA")
                .orEmpty().contains("United Kingdom"),
        )
        assertTrue(
            SeptanteLocalTextTools.execute("text-to-markdown", "- a\n- b")
                .orEmpty().contains("- a"),
        )
        assertTrue(SeptanteLocalTextTools.usage("text-address-format").orEmpty().contains("Usage:"))
    }
}
