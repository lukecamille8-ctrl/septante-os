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

import android.content.Context
import dev.patrickgold.florisboard.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

object SeptanteAuthRepository {
    private val _state = MutableStateFlow(SeptanteAuthState())
    val state: StateFlow<SeptanteAuthState> = _state.asStateFlow()
    private var sessionStore: SecureSeptanteSessionStore? = null

    fun initialize(context: Context) {
        val store = sessionStore ?: SecureSeptanteSessionStore(context.applicationContext).also { sessionStore = it }
        val session = store.read()
        _state.value = _state.value.transition(SeptanteAuthEvent.RestoreSession(session?.email))
    }

    suspend fun login(email: String, password: String): SeptanteAuthState = withContext(Dispatchers.IO) {
        _state.value = _state.value.transition(SeptanteAuthEvent.Begin)
        val emailError = SeptanteAuthState.validateEmail(email)
        val passwordError = SeptanteAuthState.validatePassword(password)
        if (emailError != null) return@withContext error(emailError)
        if (passwordError != null) return@withContext error(passwordError)

        try {
            val result = postAuth("/auth/login", email.trim(), password)
            signedIn(result)
        } catch (exception: SeptanteAuthException) {
            error(exception.message ?: "Sign-in failed")
        } catch (_: Exception) {
            error("Unable to reach the account service")
        }
    }

    suspend fun signUp(email: String, password: String): SeptanteAuthState = withContext(Dispatchers.IO) {
        _state.value = _state.value.transition(SeptanteAuthEvent.Begin)
        val emailError = SeptanteAuthState.validateEmail(email)
        val passwordError = SeptanteAuthState.validatePassword(password)
        if (emailError != null) return@withContext error(emailError)
        if (passwordError != null) return@withContext error(passwordError)

        try {
            val result = postAuth("/auth/signup", email.trim(), password)
            signedIn(result)
        } catch (exception: SeptanteAuthException) {
            error(exception.message ?: "Sign-up failed")
        } catch (_: Exception) {
            error("Unable to reach the account service")
        }
    }

    suspend fun logout(): SeptanteAuthState = withContext(Dispatchers.IO) {
        val session = sessionStore?.read()
        if (session != null) {
            try {
                val baseUrl = configuredBaseUrl() ?: throw SeptanteAuthException("Account service is not configured")
                val connection = (URL(baseUrl + "/auth/logout").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Authorization", "Bearer ${session.accessToken}")
                    setRequestProperty("Accept", "application/json")
                }
                connection.responseCode
                connection.disconnect()
            } catch (_: Exception) {
                // Local sign-out must succeed even if the remote provider is unavailable.
            }
        }
        sessionStore?.clear()
        val signedOut = _state.value.transition(SeptanteAuthEvent.SignedOut)
        _state.value = signedOut
        signedOut
    }

    private fun postAuth(path: String, email: String, password: String): SeptanteSession {
        val baseUrl = configuredBaseUrl() ?: throw SeptanteAuthException("Account service is not configured")
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .toString()
        val connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) {
            val message = try {
                JSONObject(responseText).optString("message").ifBlank { "Account request failed" }
            } catch (_: Exception) {
                "Account request failed"
            }
            throw SeptanteAuthException(message)
        }
        val response = JSONObject(responseText)
        val token = response.optString("accessToken")
        if (token.isBlank()) throw SeptanteAuthException("Account service returned no session")
        val session = SeptanteSession(response.optString("email", email), token)
        sessionStore?.save(session)
        return session
    }

    private fun signedIn(session: SeptanteSession): SeptanteAuthState {
        val state = _state.value.transition(SeptanteAuthEvent.Authenticated(session.email))
        _state.value = state
        return state
    }

    private fun error(message: String): SeptanteAuthState {
        val state = _state.value.transition(SeptanteAuthEvent.Failed(message))
        _state.value = state
        return state
    }

    private fun configuredBaseUrl(): String? {
        val configured = BuildConfig.SEPTANTE_AUTH_BASE_URL.trim().trimEnd('/')
        if (configured.isEmpty()) return null
        val url = URL(configured)
        if (url.protocol != "https") return null
        return configured
    }
}

class SeptanteAuthException(message: String) : Exception(message)
