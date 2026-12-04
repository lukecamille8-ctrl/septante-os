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

class SeptanteCommandParserTest {
    @Test
    fun `bare action command opens the unfiltered catalog`() {
        val query = SeptanteCommandParser.argument("actions ", "actions")
        assertEquals("", query)
        assertEquals(SeptanteActionCatalog.actions, SeptanteActionCatalog.search(query.orEmpty()))
    }

    @Test
    fun `commands are case insensitive and preserve normalized arguments`() {
        assertEquals("Maps near me", SeptanteCommandParser.argument("  MAPS   Maps near me  ", "maps"))
        assertEquals("STICKER", SeptanteCommandParser.argument("ACTIONS STICKER", "actions"))
        assertNull(SeptanteCommandParser.argument("actionable maps", "actions"))
    }
}
