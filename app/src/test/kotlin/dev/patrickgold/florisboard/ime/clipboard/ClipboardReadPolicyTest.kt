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

package dev.patrickgold.florisboard.ime.clipboard

import dev.patrickgold.florisboard.ime.text.key.KeyVariation
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClipboardReadPolicyTest {
    @Test
    fun `system clipboard reads require explicit consent and a sync mode`() {
        assertFalse(
            ClipboardReadPolicy.shouldReadSystemClipboard(
                explicitlyAllowed = false,
                internalClipboardEnabled = true,
                isSensitiveInput = false,
                syncBehavior = ClipboardSyncBehavior.ALL_EVENTS,
            ),
        )
        assertFalse(
            ClipboardReadPolicy.shouldReadSystemClipboard(
                explicitlyAllowed = true,
                internalClipboardEnabled = false,
                isSensitiveInput = false,
                syncBehavior = ClipboardSyncBehavior.ALL_EVENTS,
            ),
        )
        assertFalse(
            ClipboardReadPolicy.shouldReadSystemClipboard(
                explicitlyAllowed = true,
                internalClipboardEnabled = true,
                isSensitiveInput = false,
                syncBehavior = ClipboardSyncBehavior.NO_EVENTS,
            ),
        )
        assertTrue(
            ClipboardReadPolicy.shouldReadSystemClipboard(
                explicitlyAllowed = true,
                internalClipboardEnabled = true,
                isSensitiveInput = false,
                syncBehavior = ClipboardSyncBehavior.ALL_EVENTS,
            ),
        )
    }

    @Test
    fun `system clipboard reads are blocked in incognito and password fields`() {
        assertTrue(ClipboardReadPolicy.isSensitiveInput(true, KeyVariation.NORMAL))
        assertTrue(ClipboardReadPolicy.isSensitiveInput(false, KeyVariation.PASSWORD))
        assertFalse(ClipboardReadPolicy.isSensitiveInput(false, KeyVariation.NORMAL))

        assertFalse(
            ClipboardReadPolicy.shouldReadSystemClipboard(
                explicitlyAllowed = true,
                internalClipboardEnabled = true,
                isSensitiveInput = true,
                syncBehavior = ClipboardSyncBehavior.ALL_EVENTS,
            ),
        )
    }

    @Test
    fun `all supported sync modes remain available after explicit consent`() {
        listOf(
            ClipboardSyncBehavior.ONLY_SET_EVENTS,
            ClipboardSyncBehavior.ONLY_CLEAR_EVENTS,
            ClipboardSyncBehavior.ALL_EVENTS,
        ).forEach { behavior ->
            assertTrue(
                ClipboardReadPolicy.shouldReadSystemClipboard(
                    explicitlyAllowed = true,
                    internalClipboardEnabled = true,
                    isSensitiveInput = false,
                    syncBehavior = behavior,
                ),
            )
        }
    }

    @Test
    fun `sensitive cleanup never expires pinned clips`() {
        assertFalse(ClipboardReadPolicy.shouldAutoCleanSensitiveClip(isPinned = true, isSensitive = true))
        assertTrue(ClipboardReadPolicy.shouldAutoCleanSensitiveClip(isPinned = false, isSensitive = true))
        assertFalse(ClipboardReadPolicy.shouldAutoCleanSensitiveClip(isPinned = false, isSensitive = false))
    }

    @Test
    fun `system-marked sensitive clips are not imported into history`() {
        assertFalse(ClipboardReadPolicy.shouldImportSystemClip(isSensitive = true))
        assertTrue(ClipboardReadPolicy.shouldImportSystemClip(isSensitive = false))
    }
}
