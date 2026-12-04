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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import kotlinx.coroutines.launch

@Composable
fun AccountScreen() = FlorisScreen {
    title = "Septante account"
    previewFieldVisible = false
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { SeptanteAuthRepository.initialize(context) }
    val authState by SeptanteAuthRepository.state.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var signUpMode by remember { mutableStateOf(false) }

    content {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (authState.isSignedIn) "Signed in" else "No account required for typing")
            authState.email?.let { Text(it) }
            authState.message?.let { Text(it) }

            if (!authState.isSignedIn) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = authState.status != SeptanteAuthStatus.SIGNING_IN,
                        onClick = {
                            scope.launch {
                                if (signUpMode) {
                                    SeptanteAuthRepository.signUp(email, password)
                                } else {
                                    SeptanteAuthRepository.login(email, password)
                                }
                            }
                        },
                    ) {
                        Text(if (signUpMode) "Sign up" else "Log in")
                    }
                    Button(onClick = { signUpMode = !signUpMode }) {
                        Text(if (signUpMode) "Use log in" else "Use sign up")
                    }
                }
                Text("A build-specific HTTPS account provider must be configured. Passwords are never stored locally.")
            } else {
                Button(onClick = {
                    scope.launch { SeptanteAuthRepository.logout() }
                }) {
                    Text("Sign out")
                }
            }
        }
    }
}
