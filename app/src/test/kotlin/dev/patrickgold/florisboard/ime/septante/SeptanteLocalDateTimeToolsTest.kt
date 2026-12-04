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

class SeptanteLocalDateTimeToolsTest {
    @Test
    fun `date difference is signed and date addition clamps month ends`() {
        assertEquals(
            "Difference: 30 days",
            SeptanteLocalDateTimeTools.execute("text-date-difference", "2024-01-01 to 2024-01-31"),
        )
        assertEquals(
            "Difference: -30 days",
            SeptanteLocalDateTimeTools.execute("text-date-difference", "2024-01-31 to 2024-01-01"),
        )
        assertEquals("2024-02-29", SeptanteLocalDateTimeTools.execute("text-date-add", "2024-01-31 + 1 month"))
        assertEquals("2023-12-27", SeptanteLocalDateTimeTools.execute("text-date-add", "2024-01-03 - 1 week"))
        assertNull(SeptanteLocalDateTimeTools.execute("text-date-add", "2024-02-30 + 1 day"))
    }

    @Test
    fun `time zone conversion rejects invalid and ambiguous local times`() {
        assertEquals(
            "2024-01-01T17:00:00Z[UTC]",
            SeptanteLocalDateTimeTools.execute(
                "text-time-zone",
                "2024-01-01 09:00 America/Los_Angeles to UTC",
            ),
        )
        assertNull(SeptanteLocalDateTimeTools.execute(
            "text-time-zone",
            "2024-11-03 01:30 America/New_York to UTC",
        ))
        assertNull(SeptanteLocalDateTimeTools.execute(
            "text-time-zone",
            "2024-03-10 02:30 America/New_York to UTC",
        ))
    }

    @Test
    fun `timestamp converter requires explicit unix units and supports ISO UTC input`() {
        assertEquals(
            "UTC: 2025-01-01T00:00:00Z",
            SeptanteLocalDateTimeTools.execute("text-timestamp", "unix 1735689600 seconds"),
        )
        assertEquals(
            "Unix seconds: 1735689600\nUnix milliseconds: 1735689600000",
            SeptanteLocalDateTimeTools.execute("text-timestamp", "2025-01-01T00:00:00Z"),
        )
        assertNull(SeptanteLocalDateTimeTools.execute("text-timestamp", "1735689600"))
    }
}
