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

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import dev.patrickgold.florisboard.editorInstance
import dev.patrickgold.florisboard.ime.editor.EditorInstance
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SeptanteWindowStatus {
    EMPTY,
    LOADING,
    READY,
    ERROR,
}

enum class SeptanteHandoffType {
    NONE,
    WEB,
    MAPS,
    MUSIC,
}

data class SeptanteMessage(
    val role: String,
    val text: String,
)

data class SeptanteResultWindowState(
    val title: String,
    val source: String,
    val output: String,
    val localOnly: Boolean = true,
    val operation: SeptanteOperation? = null,
    val sourceStart: Int = -1,
    val sourceEnd: Int = -1,
    val status: SeptanteWindowStatus = SeptanteWindowStatus.EMPTY,
    val messages: List<SeptanteMessage> = emptyList(),
    val searchQuery: String? = null,
    val handoffType: SeptanteHandoffType = SeptanteHandoffType.NONE,
    val notice: String? = null,
    val sourceOriginal: String = source,
)

object SeptanteRuntime {
    private val _windowState = MutableStateFlow<SeptanteResultWindowState?>(null)
    val windowState: StateFlow<SeptanteResultWindowState?> = _windowState.asStateFlow()
    private val _savedResults = MutableStateFlow<List<String>>(emptyList())
    val savedResults: StateFlow<List<String>> = _savedResults.asStateFlow()

    fun loadSavedResults(context: Context) {
        _savedResults.value = readSavedResults(
            context.applicationContext.getSharedPreferences(SAVED_RESULTS_PREFS, Context.MODE_PRIVATE),
        )
    }

    fun open(context: Context, sourceOverride: String? = null) {
        val editorInstance by context.editorInstance()
        val content = editorInstance.activeContent
        val selected = content.selectedText
        val source = sourceOverride
            ?: selected.takeIf { it.isNotEmpty() } ?: content.currentWordText
        val sourceRange = if (selected.isNotEmpty()) content.selection else content.currentWord
        val sourceOriginal = selected.takeIf { it.isNotEmpty() } ?: content.currentWordText
        val exceedsLimit = source.length > SeptanteTextLimits.MAX_TEXT_LENGTH
        _windowState.value = SeptanteResultWindowState(
            title = "Septante",
            source = source,
            output = source,
            status = if (exceedsLimit) SeptanteWindowStatus.ERROR else SeptanteWindowStatus.EMPTY,
            notice = if (exceedsLimit) "Select no more than 32,768 UTF-16 code units for local actions" else null,
            sourceStart = if (sourceRange.isValid) sourceRange.start else -1,
            sourceEnd = if (sourceRange.isValid) sourceRange.end else -1,
            sourceOriginal = sourceOriginal,
        )
    }

    fun openAccountSettings(context: Context): Boolean {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("ui://florisboard/settings/account"),
        ).addCategory(Intent.CATEGORY_BROWSABLE)
        return launchExternal(context, intent)
    }

    fun updateSource(source: String) {
        val current = _windowState.value ?: return
        val exceedsLimit = source.length > SeptanteTextLimits.MAX_TEXT_LENGTH
        _windowState.value = current.copy(
            source = source,
            output = source,
            status = if (exceedsLimit) SeptanteWindowStatus.ERROR else SeptanteWindowStatus.READY,
            notice = if (exceedsLimit) "Select no more than 32,768 UTF-16 code units for local actions" else null,
        )
    }

    fun transform(operation: SeptanteOperationKind) {
        val current = _windowState.value ?: return
        if (current.source.length > SeptanteTextLimits.MAX_TEXT_LENGTH) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                notice = "Select no more than 32,768 UTF-16 code units for local actions",
            )
            return
        }
        val output = SeptanteTransformations.transform(current.source, operation)
        if (output == null) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                notice = "Unable to process this expression",
            )
            return
        }
        if (!SeptanteTextLimits.allowsTransform(current.source, output)) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                notice = "The result exceeds the 32,768 UTF-16 code-unit limit",
            )
            return
        }
        _windowState.value = current.copy(
            output = output,
            status = SeptanteWindowStatus.READY,
            notice = null,
        )
    }

    fun runLocalTextTool(actionId: String) {
        val current = _windowState.value ?: return
        val output = SeptanteLocalTextTools.execute(actionId, current.source)
        if (output == null) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                notice = SeptanteLocalTextTools.usage(actionId)
                    ?: "This tool could not process the current text",
            )
            return
        }
        _windowState.value = current.copy(
            output = output,
            status = SeptanteWindowStatus.READY,
            notice = "Local preview only. Choose Insert or Replace to apply it.",
        )
    }

    fun close() {
        _windowState.value = null
    }

    fun sendRequest(request: String) {
        val initial = _windowState.value ?: return
        val trimmed = request.trim()
        if (trimmed.isEmpty()) {
            _windowState.value = initial.copy(
                status = SeptanteWindowStatus.ERROR,
                searchQuery = null,
                handoffType = SeptanteHandoffType.NONE,
                notice = "Enter a request",
            )
            return
        }
        if (trimmed.length > SeptanteTextLimits.MAX_TEXT_LENGTH) {
            _windowState.value = initial.copy(
                status = SeptanteWindowStatus.ERROR,
                searchQuery = null,
                handoffType = SeptanteHandoffType.NONE,
                notice = "Requests are limited to 32,768 UTF-16 code units",
            )
            return
        }
        val current = initial.copy(searchQuery = null, handoffType = SeptanteHandoffType.NONE)
        val messages = current.messages + SeptanteMessage("You", trimmed)
        val normalized = trimmed.lowercase(Locale.ROOT)
        val searchQuery = SeptanteCommandParser.argument(trimmed, "search")
        val actionsQuery = SeptanteCommandParser.argument(trimmed, "actions")
        val mapsQuery = SeptanteCommandParser.argument(trimmed, "maps")
        val musicQuery = SeptanteCommandParser.argument(trimmed, "music")
        val imageQuery = SeptanteCommandParser.argument(trimmed, "image")
        when {
            searchQuery != null -> {
                if (searchQuery.isEmpty()) {
                    _windowState.value = current.copy(
                        status = SeptanteWindowStatus.ERROR,
                        messages = messages,
                        notice = "Enter text to search",
                    )
                } else {
                    _windowState.value = current.copy(
                        status = SeptanteWindowStatus.READY,
                        messages = messages,
                        searchQuery = searchQuery,
                        handoffType = SeptanteHandoffType.WEB,
                        notice = "Search request ready. It opens the browser only when you tap Open search.",
                    )
                }
                return
            }
            actionsQuery != null -> {
                val matches = SeptanteActionCatalog.search(actionsQuery)
                val summary = if (matches.isEmpty()) {
                    "No matching actions"
                } else {
                    matches.joinToString("\n") { action ->
                        "${action.category}: ${action.name} — ${when (action.availability) {
                            SeptanteActionAvailability.AVAILABLE -> "available"
                            SeptanteActionAvailability.EXTERNAL_APP -> "opens with permission"
                            SeptanteActionAvailability.PROVIDER_REQUIRED -> "provider required"
                        }}"
                    }
                }
                _windowState.value = current.copy(
                    status = SeptanteWindowStatus.READY,
                    messages = messages + SeptanteMessage("Septante", summary),
                    notice = "Action catalog is searchable and does not run actions without approval.",
                )
                return
            }
            mapsQuery != null -> {
                if (mapsQuery.isEmpty()) {
                    _windowState.value = current.copy(
                        status = SeptanteWindowStatus.ERROR,
                        messages = messages,
                        notice = "Enter a place or address to search",
                    )
                    return
                }
                _windowState.value = current.copy(
                    status = SeptanteWindowStatus.READY,
                    messages = messages,
                    searchQuery = mapsQuery,
                    handoffType = SeptanteHandoffType.MAPS,
                    notice = "Maps request ready. Choose Open Maps to leave Septante.",
                )
                return
            }
            musicQuery != null -> {
                if (musicQuery.isEmpty()) {
                    _windowState.value = current.copy(
                        status = SeptanteWindowStatus.ERROR,
                        messages = messages,
                        notice = "Enter an artist, song, or album to search",
                    )
                    return
                }
                _windowState.value = current.copy(
                    status = SeptanteWindowStatus.READY,
                    messages = messages,
                    searchQuery = musicQuery,
                    handoffType = SeptanteHandoffType.MUSIC,
                    notice = "Music request ready. Choose Open music to hand off to an installed app/provider.",
                )
                return
            }
            imageQuery != null -> {
                _windowState.value = current.copy(
                    status = SeptanteWindowStatus.READY,
                    messages = messages + SeptanteMessage(
                        "Septante",
                        "Image generation unavailable: no configured image-generation provider is present. No request or image data was sent.",
                    ),
                    notice = "Provider required",
                )
                return
            }
        }
        val calculateQuery = SeptanteCommandParser.argument(trimmed, "calculate")
        val uppercaseQuery = SeptanteCommandParser.argument(trimmed, "uppercase")
        val lowercaseQuery = SeptanteCommandParser.argument(trimmed, "lowercase")
        val bulletsQuery = SeptanteCommandParser.argument(trimmed, "bullets")
        val percentQuery = SeptanteCommandParser.argument(trimmed, "percent")
        val response = when {
            calculateQuery != null ->
                SeptanteTransformations.calculate(calculateQuery)?.let { "Result: $it" }
            percentQuery != null && percentQuery.startsWith("change ", ignoreCase = true) ->
                SeptanteTransformations.calculatePercentageChange(percentQuery.substringAfter(' '))
                    ?.let { "Percentage change: $it%" }
            percentQuery != null ->
                SeptanteTransformations.calculate(percentQuery)?.let { "Result: $it" }
            uppercaseQuery != null ->
                SeptanteTransformations.transform(uppercaseQuery, SeptanteOperationKind.UPPERCASE)
            lowercaseQuery != null ->
                SeptanteTransformations.transform(lowercaseQuery, SeptanteOperationKind.LOWERCASE)
            bulletsQuery != null ->
                SeptanteTransformations.transform(bulletsQuery, SeptanteOperationKind.TO_BULLETS)
            normalized == "help" ->
                "Try: calculate 12 * 3, percent 20% of 50, percent change from 50 to 60, uppercase hello, or search Android keyboard privacy"
            else ->
                "Local assistant ready. This build has no cloud AI provider configured; no text was sent."
        }
        if (response == null) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                messages = messages,
                notice = "Unable to process that request",
            )
            return
        }
        if (!SeptanteTextLimits.allowsTransform(trimmed, response)) {
            _windowState.value = current.copy(
                status = SeptanteWindowStatus.ERROR,
                messages = messages,
                notice = "The result exceeds the 32,768 UTF-16 code-unit limit",
            )
            return
        }
        _windowState.value = current.copy(
            status = SeptanteWindowStatus.READY,
            messages = messages + SeptanteMessage("Septante", response),
            output = response,
            notice = null,
        )
    }

    fun openSearch(context: Context) {
        val query = _windowState.value?.searchQuery?.takeIf { it.isNotBlank() } ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(
            "https://www.google.com/search?q=" + Uri.encode(query),
        ))
        if (!launchExternal(context, intent)) {
            showExternalAppError("No browser is available to open search")
        }
    }

    fun openMaps(context: Context) {
        val query = _windowState.value?.searchQuery?.takeIf { it.isNotBlank() } ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query)))
        if (launchExternal(context, intent)) return
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query)),
        )
        if (!launchExternal(context, webIntent)) {
            showExternalAppError("No Maps app or browser is available")
        }
    }

    fun openMusic(context: Context) {
        val query = _windowState.value?.searchQuery?.takeIf { it.isNotBlank() } ?: return
        val spotifyIntent = Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:" + Uri.encode(query)))
        if (launchExternal(context, spotifyIntent)) return
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://open.spotify.com/search/" + Uri.encode(query)),
        )
        if (!launchExternal(context, webIntent)) {
            showExternalAppError("No music app or browser is available")
        }
    }

    fun openCalendar(context: Context) {
        val title = _windowState.value?.source?.takeIf { it.isNotBlank() }
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
        }
        if (!launchExternal(context, intent)) {
            showExternalAppError("No calendar app is available")
        }
    }

    fun share(context: Context) {
        val output = _windowState.value?.output?.takeIf { it.isNotBlank() } ?: return
        if (output.length > SeptanteTextLimits.MAX_TEXT_LENGTH) {
            _windowState.value = _windowState.value?.copy(notice = "This result is too large to share from Septante")
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, output)
        }
        context.startActivity(Intent.createChooser(intent, "Share Septante result").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun save(context: Context) {
        val output = _windowState.value?.output?.takeIf { it.isNotBlank() } ?: return
        if (output.length > SeptanteSavedResults.MAX_RESULT_LENGTH) {
            _windowState.value = _windowState.value?.copy(
                notice = "This result is too large to save locally",
            )
            return
        }
        val prefs = context.applicationContext.getSharedPreferences(SAVED_RESULTS_PREFS, Context.MODE_PRIVATE)
        val saved = SeptanteSavedResults.save(readSavedResults(prefs), output)
        writeSavedResults(prefs, saved)
        _savedResults.value = saved
        _windowState.value = _windowState.value?.copy(notice = "Saved locally")
    }

    fun removeSavedResult(context: Context, result: String) {
        val prefs = context.applicationContext.getSharedPreferences(SAVED_RESULTS_PREFS, Context.MODE_PRIVATE)
        val saved = SeptanteSavedResults.remove(readSavedResults(prefs), result)
        writeSavedResults(prefs, saved)
        _savedResults.value = saved
    }

    fun clearSavedResults(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(SAVED_RESULTS_PREFS, Context.MODE_PRIVATE)
        writeSavedResults(prefs, emptyList())
        _savedResults.value = emptyList()
    }

    fun previewSavedResult(result: String) {
        val state = _windowState.value ?: return
        if (result.length > SeptanteTextLimits.MAX_TEXT_LENGTH) {
            _windowState.value = state.copy(
                status = SeptanteWindowStatus.ERROR,
                notice = "This saved result exceeds the local action size limit",
            )
            return
        }
        _windowState.value = state.copy(
            source = result,
            output = result,
            operation = null,
            status = SeptanteWindowStatus.READY,
            searchQuery = null,
            handoffType = SeptanteHandoffType.NONE,
            notice = "Loaded locally as a preview. Choose Insert or Replace to apply it.",
        )
    }

    fun insert(context: Context) {
        val state = _windowState.value ?: return
        val editorInstance by context.editorInstance()
        val content = editorInstance.activeContent
        val selection = content.selection
        if (!selection.isValid) {
            _windowState.value = state.copy(notice = "This editor does not expose a safe range for reversible insert")
            return
        }
        val before = content.textBeforeSelection
        val after = content.textAfterSelection
        val original = content.selectedText
        if (!SeptanteTextLimits.allowsInsert(original, state.output)) {
            _windowState.value = state.copy(notice = "Insert is limited to 32,768 UTF-16 code units")
            return
        }
        if (editorInstance.replaceRange(selection.start, selection.end, state.output)) {
            _windowState.value = state.copy(
                operation = SeptanteOperation.capture(
                    start = selection.start,
                    end = selection.start + state.output.length,
                    originalText = original,
                    replacementText = state.output,
                    textBeforeSelection = before,
                    textAfterSelection = after,
                ),
                notice = "Inserted. You can undo while the text and surrounding context remain unchanged.",
            )
        } else {
            _windowState.value = state.copy(notice = "The host editor could not insert this result")
        }
    }

    fun replace(context: Context) {
        val state = _windowState.value ?: return
        val editorInstance by context.editorInstance()
        val initialContent = editorInstance.activeContent
        val selection = initialContent.selection
        if (!selection.isValid) {
            _windowState.value = state.copy(notice = "This editor does not expose a safe range for reversible replace")
            return
        }
        val useSourceRange = state.sourceStart >= 0 && state.sourceEnd >= state.sourceStart
        val start = if (useSourceRange) state.sourceStart else selection.start
        val end = if (useSourceRange) state.sourceEnd else selection.end
        if (!editorInstance.setSelection(start, end)) {
            _windowState.value = state.copy(notice = "The host editor could not select the original text")
            return
        }
        val targetContent = editorInstance.activeContent
        if (!SeptanteTextLimits.allowsReplace(state.sourceOriginal, targetContent.selectedText, state.output)) {
            editorInstance.setSelection(selection.start, selection.end)
            val notice = if (targetContent.selectedText != state.sourceOriginal) {
                "The original text changed. Reopen Septante to refresh the preview."
            } else {
                "Replace is limited to 32,768 UTF-16 code units"
            }
            _windowState.value = state.copy(notice = notice)
            return
        }
        val before = targetContent.textBeforeSelection
        val after = targetContent.textAfterSelection
        val original = targetContent.selectedText
        if (editorInstance.replaceRange(start, end, state.output)) {
            _windowState.value = state.copy(
                operation = SeptanteOperation.capture(
                    start = start,
                    end = start + state.output.length,
                    originalText = original,
                    replacementText = state.output,
                    textBeforeSelection = before,
                    textAfterSelection = after,
                ),
                notice = "Replaced. You can undo while the text and surrounding context remain unchanged.",
            )
        } else {
            editorInstance.setSelection(selection.start, selection.end)
            _windowState.value = state.copy(notice = "The host editor could not replace this text")
        }
    }

    fun undo(context: Context) {
        val state = _windowState.value ?: return
        val operation = state.operation ?: return
        val editorInstance by context.editorInstance()
        val previousSelection = editorInstance.activeContent.selection
        if (!previousSelection.isValid || !editorInstance.setSelection(operation.start, operation.end)) {
            _windowState.value = state.copy(notice = "The host editor could not select the Septante result for undo")
            return
        }
        val currentContent = editorInstance.activeContent
        if (!operation.matchesCurrentText(
                selectedText = currentContent.selectedText,
                textBeforeSelection = currentContent.textBeforeSelection,
                textAfterSelection = currentContent.textAfterSelection,
            )
        ) {
            editorInstance.setSelection(previousSelection.start, previousSelection.end)
            _windowState.value = state.copy(
                notice = "Undo is unavailable because the result or nearby text has changed",
            )
            return
        }
        if (editorInstance.replaceRange(operation.start, operation.end, operation.originalText)) {
            _windowState.value = state.copy(operation = null, notice = "Undone")
        } else {
            editorInstance.setSelection(previousSelection.start, previousSelection.end)
            _windowState.value = state.copy(notice = "The host editor could not undo this result")
        }
    }

    fun copy(context: Context) {
        val state = _windowState.value ?: return
        if (state.output.length > SeptanteTextLimits.MAX_TEXT_LENGTH) {
            _windowState.value = state.copy(notice = "This result is too large to copy from Septante")
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Septante", state.output))
    }

    private fun launchExternal(context: Context, intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun showExternalAppError(message: String) {
        _windowState.value = _windowState.value?.copy(
            status = SeptanteWindowStatus.ERROR,
            notice = message,
        )
    }

    private fun readSavedResults(prefs: android.content.SharedPreferences): List<String> {
        val count = prefs.getInt(SAVED_RESULTS_COUNT, -1)
        val stored = if (count >= 0) {
            (0 until count).mapNotNull { prefs.getString("$SAVED_RESULT_PREFIX$it", null) }
        } else {
            prefs.getStringSet(SAVED_RESULTS_LEGACY_KEY, emptySet()).orEmpty().toList().sorted()
        }
        return SeptanteSavedResults.normalize(stored)
    }

    private fun writeSavedResults(prefs: android.content.SharedPreferences, results: List<String>) {
        val normalized = SeptanteSavedResults.normalize(results)
        val editor = prefs.edit().clear().putInt(SAVED_RESULTS_COUNT, normalized.size)
        normalized.forEachIndexed { index, result ->
            editor.putString("$SAVED_RESULT_PREFIX$index", result)
        }
        editor.apply()
    }

    private const val SAVED_RESULTS_PREFS = "septante_local_results"
    private const val SAVED_RESULTS_COUNT = "count"
    private const val SAVED_RESULT_PREFIX = "item:"
    private const val SAVED_RESULTS_LEGACY_KEY = "saved"
}
