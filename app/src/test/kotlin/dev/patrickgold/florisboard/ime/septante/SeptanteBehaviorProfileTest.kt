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

class SeptanteBehaviorProfileTest {
    @Test
    fun `recommendation ranks only supported fixed dock actions`() {
        assertEquals(
            "uppercase",
            SeptanteBehaviorProfile.recommendedDockAction(
                mapOf(
                    "calculate" to 3,
                    "uppercase" to 5,
                    "unknown" to 100,
                ),
            ),
        )
    }

    @Test
    fun `recommendation ties are stable and empty counts do not add a dock action`() {
        assertEquals(
            "calculate",
            SeptanteBehaviorProfile.recommendedDockAction(
                mapOf("uppercase" to 2, "calculate" to 2),
            ),
        )
        assertNull(SeptanteBehaviorProfile.recommendedDockAction(mapOf("calculate" to 0)))
        assertNull(SeptanteBehaviorProfile.recommendedDockAction(mapOf("unknown" to 3)))
    }
}
