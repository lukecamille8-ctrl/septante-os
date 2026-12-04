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

package dev.patrickgold.florisboard.app.account

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeptanteAuthStateTest {
    @Test
    fun `email and password validation rejects unsafe incomplete input`() {
        assertNotNull(SeptanteAuthState.validateEmail(""))
        assertNotNull(SeptanteAuthState.validateEmail("invalid"))
        assertNull(SeptanteAuthState.validateEmail("person@example.com"))
        assertNotNull(SeptanteAuthState.validatePassword("short"))
        assertNull(SeptanteAuthState.validatePassword("long-enough"))
    }

    @Test
    fun `signed out is the default and signed in is explicit`() {
        val signedOut = SeptanteAuthState()
        val signedIn = SeptanteAuthState(
            status = SeptanteAuthStatus.SIGNED_IN,
            email = "person@example.com",
        )
        assertEquals(SeptanteAuthStatus.SIGNED_OUT, signedOut.status)
        assertFalse(signedOut.isSignedIn)
        assertTrue(signedIn.isSignedIn)
    }

    @Test
    fun `error state carries an action-safe message`() {
        val error = SeptanteAuthState(
            status = SeptanteAuthStatus.ERROR,
            message = "Unable to reach the account service",
        )
        assertEquals("Unable to reach the account service", error.message)
        assertFalse(error.isSignedIn)
    }

    @Test
    fun `sign in failure and sign out transitions clear stale session identity`() {
        val signingIn = SeptanteAuthState().transition(SeptanteAuthEvent.Begin)
        assertEquals(SeptanteAuthStatus.SIGNING_IN, signingIn.status)

        val signedIn = signingIn.transition(SeptanteAuthEvent.Authenticated("person@example.com"))
        assertTrue(signedIn.isSignedIn)
        assertEquals("person@example.com", signedIn.email)

        val failed = signedIn.transition(SeptanteAuthEvent.Failed("Provider unavailable"))
        assertEquals(SeptanteAuthStatus.ERROR, failed.status)
        assertNull(failed.email)
        assertEquals("Provider unavailable", failed.message)

        val signedOut = failed.transition(SeptanteAuthEvent.SignedOut)
        assertEquals(SeptanteAuthStatus.SIGNED_OUT, signedOut.status)
        assertNull(signedOut.email)
        assertNull(signedOut.message)
    }

    @Test
    fun `restored session exposes email without exposing a token in auth state`() {
        val restored = SeptanteAuthState().transition(
            SeptanteAuthEvent.RestoreSession("person@example.com"),
        )
        assertTrue(restored.isSignedIn)
        assertEquals("person@example.com", restored.email)
        assertNull(restored.message)
    }
}
