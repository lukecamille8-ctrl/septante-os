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

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.ime.keyboard.FlorisImeSizing
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import dev.patrickgold.florisboard.app.account.SeptanteAuthRepository
import dev.patrickgold.florisboard.app.account.SeptanteAuthStatus
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.lib.compose.FlorisConfirmDeleteDialog
import dev.patrickgold.florisboard.ime.smartbar.quickaction.QuickAction
import dev.patrickgold.florisboard.ime.text.keyboard.TextKeyData
import dev.patrickgold.jetpref.datastore.model.observeAsState
import kotlinx.coroutines.launch
import org.florisboard.lib.snygg.ui.SnyggBox
import org.florisboard.lib.snygg.ui.SnyggButton
import org.florisboard.lib.snygg.ui.SnyggText

@Composable
fun SeptanteResultWindow() {
    val state by SeptanteRuntime.windowState.collectAsState()
    val savedResults by SeptanteRuntime.savedResults.collectAsState()
    val context = LocalContext.current
    val result = state ?: return
    var request by remember { mutableStateOf("") }
    var showSavedResults by remember { mutableStateOf(false) }
    var showLocalTools by remember { mutableStateOf(false) }
    var localToolQuery by remember { mutableStateOf("") }
    var confirmClearSavedResults by remember { mutableStateOf(false) }
    val previewStats = remember(result.output) { SeptanteTextAnalysis.analyze(result.output) }
    val localTools = remember(localToolQuery) {
        SeptanteActionCatalog.search(localToolQuery)
            .filter {
                (it.id.startsWith("text-") || it.id.startsWith("unit-") || it.id.startsWith("finance-") ||
                    it.id.startsWith("file-") || it.id.startsWith("color-")) &&
                    it.availability == SeptanteActionAvailability.AVAILABLE
            }
    }
    androidx.compose.runtime.LaunchedEffect(context) {
        SeptanteRuntime.loadSavedResults(context)
    }

    SnyggBox(
        elementName = FlorisImeUi.Window.elementName,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = FlorisImeSizing.smartbarHeight * 3),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SnyggText(text = result.title)
                SnyggButton(
                    elementName = FlorisImeUi.Key.elementName,
                    onClick = { SeptanteRuntime.close() },
                ) {
                    SnyggText(text = "Close")
                }
            }
            BasicTextField(
                value = result.source,
                onValueChange = SeptanteRuntime::updateSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                textStyle = TextStyle.Default,
            )
            SnyggText(text = "Preview")
            SnyggText(text = result.output)
            if (previewStats != null) {
                SnyggText(
                    text = "Preview counts: ${previewStats.words} words, " +
                        "${previewStats.characters} characters (Unicode code points)",
                )
            } else {
                SnyggText(text = "Preview counts unavailable above 32,768 UTF-16 code units")
            }
            for (message in result.messages.takeLast(4)) {
                SnyggText(text = "${message.role}: ${message.text}")
            }
            result.notice?.let { SnyggText(text = it) }
            if (result.status == SeptanteWindowStatus.LOADING) {
                SnyggText(text = "Working locally...")
            }
            if (result.status == SeptanteWindowStatus.ERROR) {
                SnyggText(text = "Check the request and try again.")
            }
            BasicTextField(
                value = request,
                onValueChange = { request = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                textStyle = TextStyle.Default,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.sendRequest(request)
                }) { SnyggText(text = "Send") }
                when (result.handoffType) {
                    SeptanteHandoffType.WEB -> SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                        SeptanteRuntime.openSearch(context)
                    }) { SnyggText(text = "Open search") }
                    SeptanteHandoffType.MAPS -> SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                        SeptanteRuntime.openMaps(context)
                    }) { SnyggText(text = "Open Maps") }
                    SeptanteHandoffType.MUSIC -> SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                        SeptanteRuntime.openMusic(context)
                    }) { SnyggText(text = "Open music") }
                    SeptanteHandoffType.NONE -> Unit
                }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.save(context)
                }) { SnyggText(text = "Save") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    showLocalTools = !showLocalTools
                    if (showLocalTools) localToolQuery = ""
                }) { SnyggText(text = "Text tools") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    showSavedResults = !showSavedResults
                    if (showSavedResults) SeptanteRuntime.loadSavedResults(context)
                }) { SnyggText(text = "Saved (${savedResults.size})") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.share(context)
                }) { SnyggText(text = "Share") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.openCalendar(context)
                }) { SnyggText(text = "Calendar") }
            }
            if (showLocalTools) {
                SnyggText(text = "Find a local tool")
                BasicTextField(
                    value = localToolQuery,
                    onValueChange = { localToolQuery = it },
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    textStyle = TextStyle.Default,
                )
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 112.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    localTools.chunked(3).forEach { rowTools ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            rowTools.forEach { tool ->
                                SnyggButton(
                                    elementName = FlorisImeUi.Key.elementName,
                                    onClick = {
                                        SeptanteRuntime.runLocalTextTool(tool.id)
                                        showLocalTools = false
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { SnyggText(text = tool.name) }
                            }
                            repeat(3 - rowTools.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (localTools.isEmpty()) SnyggText(text = "No matching local text tools")
                }
            }
            if (showSavedResults) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 112.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SnyggText(text = "Saved on this device")
                        if (savedResults.isNotEmpty()) {
                            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                                confirmClearSavedResults = true
                            }) { SnyggText(text = "Clear all") }
                        }
                    }
                    if (savedResults.isEmpty()) {
                        SnyggText(text = "No saved results")
                    } else {
                        savedResults.forEach { saved ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SnyggButton(
                                    elementName = FlorisImeUi.Key.elementName,
                                    onClick = {
                                        SeptanteRuntime.previewSavedResult(saved)
                                        showSavedResults = false
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    SnyggText(text = saved.replace('\n', ' ').take(32))
                                }
                                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                                    SeptanteRuntime.removeSavedResult(context, saved)
                                }) { SnyggText(text = "Delete") }
                            }
                        }
                        if (confirmClearSavedResults) {
                            FlorisConfirmDeleteDialog(
                                onConfirm = {
                                    SeptanteRuntime.clearSavedResults(context)
                                    confirmClearSavedResults = false
                                },
                                onDismiss = { confirmClearSavedResults = false },
                                what = "all saved Septante results",
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.CALCULATE)
                }) { SnyggText(text = "Calculate") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.sendRequest("percent ${result.source}")
                }) { SnyggText(text = "Percent of") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.sendRequest("percent change ${result.source}")
                }) { SnyggText(text = "Percent change") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.UPPERCASE)
                }) { SnyggText(text = "Upper") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.LOWERCASE)
                }) { SnyggText(text = "Lower") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.TITLE_CASE)
                }) { SnyggText(text = "Title") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.TRIM)
                }) { SnyggText(text = "Trim") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.SENTENCE_CASE)
                }) { SnyggText(text = "Sentence") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.TO_BULLETS)
                }) { SnyggText(text = "Bullets") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteRuntime.transform(SeptanteOperationKind.REMOVE_LINE_BREAKS)
                }) { SnyggText(text = "Clean whitespace") }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = { SeptanteRuntime.copy(context) }) {
                    SnyggText(text = "Copy")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SnyggButton(FlorisImeUi.Key.elementName, onClick = { SeptanteRuntime.insert(context) }) {
                    SnyggText(text = "Insert")
                }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = { SeptanteRuntime.replace(context) }) {
                    SnyggText(text = "Replace")
                }
                if (result.operation != null) {
                    SnyggButton(FlorisImeUi.Key.elementName, onClick = { SeptanteRuntime.undo(context) }) {
                        SnyggText(text = "Undo")
                    }
                }
            }
        }
    }
}

@Composable
fun SeptanteDock() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by FlorisPreferenceStore
    val behaviorPersonalization by prefs.septante.behaviorPersonalization.observeAsState()
    val largeControls by prefs.septante.accessibilityCompactControls.observeAsState()
    val authState by SeptanteAuthRepository.state.collectAsState()
    val behaviorCounts by SeptanteBehaviorProfile.counts.collectAsState()
    LaunchedEffect(context) {
        SeptanteBehaviorProfile.load(context)
        SeptanteAuthRepository.initialize(context)
    }
    val recommendedAction = if (behaviorPersonalization) {
        SeptanteBehaviorProfile.recommendedDockAction(behaviorCounts)
    } else null
    val controlHeight = if (largeControls) 52.dp else FlorisImeSizing.smartbarHeight
    SnyggBox(
        elementName = FlorisImeUi.Window.elementName,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = controlHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = controlHeight)
                .padding(horizontal = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SnyggButton(FlorisImeUi.Key.elementName, onClick = { SeptanteRuntime.open(context) },
                modifier = Modifier.heightIn(min = controlHeight)) {
                SnyggText(text = "Septante")
            }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteBehaviorProfile.record(context, "calculate", behaviorPersonalization)
                SeptanteRuntime.open(context)
                SeptanteRuntime.transform(SeptanteOperationKind.CALCULATE)
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Calculate") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteBehaviorProfile.record(context, "uppercase", behaviorPersonalization)
                SeptanteRuntime.open(context)
                SeptanteRuntime.transform(SeptanteOperationKind.UPPERCASE)
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Upper") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteBehaviorProfile.record(context, "lowercase", behaviorPersonalization)
                SeptanteRuntime.open(context)
                SeptanteRuntime.transform(SeptanteOperationKind.LOWERCASE)
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Lower") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteRuntime.open(context)
                val source = SeptanteRuntime.windowState.value?.source.orEmpty()
                SeptanteRuntime.sendRequest("maps $source")
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Maps") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteRuntime.open(context)
                val source = SeptanteRuntime.windowState.value?.source.orEmpty()
                SeptanteRuntime.sendRequest("music $source")
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Music") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteRuntime.open(context)
                SeptanteRuntime.sendRequest("actions ")
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Actions") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                SeptanteRuntime.open(context)
                SeptanteRuntime.sendRequest("image")
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Image") }
            SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                QuickAction.InsertKey(TextKeyData.IME_UI_MODE_MEDIA).apply {
                    onPointerDown(context)
                    onPointerUp(context)
                }
            }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Emoji") }
            if (authState.isSignedIn) {
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    scope.launch { SeptanteAuthRepository.logout() }
                }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Sign out") }
            } else {
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    if (!SeptanteRuntime.openAccountSettings(context)) {
                        Toast.makeText(context, "Unable to open account settings", Toast.LENGTH_SHORT).show()
                    }
                }, modifier = Modifier.heightIn(min = controlHeight)) { SnyggText(text = "Account") }
            }
            if (recommendedAction != null) {
                val actionLabel = when (recommendedAction) {
                    "calculate" -> "Calculate"
                    "uppercase" -> "Upper"
                    else -> "Lower"
                }
                SnyggButton(FlorisImeUi.Key.elementName, onClick = {
                    SeptanteBehaviorProfile.record(context, recommendedAction, behaviorPersonalization)
                    SeptanteRuntime.open(context)
                    val operation = when (recommendedAction) {
                        "calculate" -> SeptanteOperationKind.CALCULATE
                        "uppercase" -> SeptanteOperationKind.UPPERCASE
                        else -> SeptanteOperationKind.LOWERCASE
                    }
                    SeptanteRuntime.transform(operation)
                }, modifier = Modifier.heightIn(min = controlHeight)) {
                    SnyggText(text = "Popular: $actionLabel")
                }
            }
        }
    }
}
