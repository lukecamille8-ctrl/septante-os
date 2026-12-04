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

package dev.patrickgold.florisboard.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.ime.septante.SeptanteBehaviorProfile
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.PreferenceGroup
import dev.patrickgold.jetpref.datastore.ui.SwitchPreference
import kotlinx.coroutines.launch

@Composable
fun PrivacyScreen() = FlorisScreen {
    title = "Privacy"
    previewFieldVisible = false
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    content {
        LaunchedEffect(Unit) { SeptanteBehaviorProfile.load(context) }
        val behaviorCounts by SeptanteBehaviorProfile.counts.collectAsState()
        PreferenceGroup(title = "Behavior personalization") {
            SwitchPreference(
                prefs.septante.behaviorPersonalization,
                title = "Behavior-informed suggestions",
                summary = "Opt in to local, derived workflow preferences. Pinned controls never move automatically.",
            )
            Preference(
                title = "Cloud behavior signals",
                summary = "Not available. Septante does not send behavior profiles to a server.",
            )
        }
        PreferenceGroup(title = "Accessibility and voice") {
            SwitchPreference(
                prefs.septante.accessibilityCompactControls,
                title = "Large, stable controls",
                summary = "Keep action targets accessible and preserve core key positions.",
            )
            Preference(
                title = "Voice input",
                summary = "Uses the device's configured voice input method. Septante does not record audio itself.",
            )
        }
        PreferenceGroup(title = "Privacy controls") {
            Preference(
                title = "Stored personalization data",
                summary = behaviorCounts.entries
                    .sortedByDescending { it.value }
                    .joinToString { "${it.key}: ${it.value}" }
                    .ifBlank { "No activity data stored. No raw text, keystrokes, clipboard bodies or audio are collected." },
            )
            Preference(
                title = "Reset personalization",
                summary = "Erase derived action counts and turn off personalization.",
                onClick = {
                    scope.launch {
                        prefs.septante.behaviorPersonalization.set(false)
                        SeptanteBehaviorProfile.clear(context)
                    }
                },
            )
        }
    }
}
