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

enum class SeptanteAuthStatus {
    SIGNED_OUT,
    SIGNING_IN,
    SIGNED_IN,
    ERROR,
}

sealed class SeptanteAuthEvent {
    object Begin : SeptanteAuthEvent()
    data class RestoreSession(val email: String?) : SeptanteAuthEvent()
    data class Authenticated(val email: String) : SeptanteAuthEvent()
    data class Failed(val message: String) : SeptanteAuthEvent()
    object SignedOut : SeptanteAuthEvent()
}

data class SeptanteAuthState(
    val status: SeptanteAuthStatus = SeptanteAuthStatus.SIGNED_OUT,
    val email: String? = null,
    val message: String? = null,
) {
    val isSignedIn get() = status == SeptanteAuthStatus.SIGNED_IN

    fun transition(event: SeptanteAuthEvent): SeptanteAuthState = when (event) {
        SeptanteAuthEvent.Begin -> SeptanteAuthState(SeptanteAuthStatus.SIGNING_IN)
        is SeptanteAuthEvent.RestoreSession -> event.email?.let {
            SeptanteAuthState(SeptanteAuthStatus.SIGNED_IN, it)
        } ?: SeptanteAuthState()
        is SeptanteAuthEvent.Authenticated ->
            SeptanteAuthState(SeptanteAuthStatus.SIGNED_IN, event.email)
        is SeptanteAuthEvent.Failed ->
            SeptanteAuthState(SeptanteAuthStatus.ERROR, message = event.message)
        SeptanteAuthEvent.SignedOut -> SeptanteAuthState()
    }

    companion object {
        fun validateEmail(email: String): String? {
            val normalized = email.trim()
            return when {
                normalized.isEmpty() -> "Enter an email address"
                !normalized.contains('@') || normalized.startsWith('@') ||
                    normalized.endsWith('@') || normalized.contains("..") ->
                    "Enter a valid email address"
                else -> null
            }
        }

        fun validatePassword(password: String): String? = when {
            password.isEmpty() -> "Enter a password"
            password.length < 8 -> "Password must be at least 8 characters"
            else -> null
        }
    }
}
