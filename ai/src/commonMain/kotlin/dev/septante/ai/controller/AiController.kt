package dev.septante.ai.controller

import dev.septante.ai.clipboard.ClipboardRetention
import dev.septante.ai.clipboard.ClipboardVault
import dev.septante.ai.editor.CursorCommand
import dev.septante.ai.editor.EditHistoryManager
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.model.AiTask
import dev.septante.ai.model.AiTone
import dev.septante.ai.model.AiUiState
import dev.septante.ai.model.InputContextSnapshot
import dev.septante.ai.model.KeyboardBarPanel
import dev.septante.ai.router.AiRouter
import dev.septante.ai.tools.CaseStyle
import dev.septante.ai.tools.MarkdownStyle
import dev.septante.ai.tools.PowerToolsEngine
import dev.septante.ai.tools.TextMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Cross-platform bridge implemented by Android (InputConnection) and iOS (UITextDocumentProxy).
 */
interface TextContextBridge {
    fun captureSnapshot(): InputContextSnapshot
    fun commitGeneratedText(text: String, replaceSelection: Boolean)
    fun executeCursorCommand(command: CursorCommand, extendSelection: Boolean) {}
    fun replaceRecentText(expectedCurrentText: String, replacementText: String): Boolean = false
}

/**
 * Unidirectional Data Flow (UDF) state holder for Septante's expandable toolbar,
 * AI bar, Undo/Redo, Navigation Pad, multi-clip Clipboard Vault, and Power Tools.
 */
class AiController(
    private val router: AiRouter,
    private val bridge: TextContextBridge,
    private val scope: CoroutineScope,
    val history: EditHistoryManager = EditHistoryManager(),
    val clipboardVault: ClipboardVault = ClipboardVault(),
) {
    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequest: AiRequest? = null
    private var lastWasSelectionReplace: Boolean = false
    private var pendingOriginalText: String = ""

    fun toggleToolbarExpanded() {
        _uiState.update { it.copy(isToolbarExpanded = !it.isToolbarExpanded) }
    }

    fun setToolbarExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isToolbarExpanded = expanded) }
    }

    fun switchPanel(panel: KeyboardBarPanel) {
        _uiState.update { it.copy(activePanel = panel, isToolbarExpanded = true) }
    }

    fun toggleSelectionMode() {
        _uiState.update { it.copy(isSelectionMode = !it.isSelectionMode) }
    }

    fun toggleIncognitoMode() {
        _uiState.update { it.copy(isIncognitoMode = !it.isIncognitoMode) }
    }

    fun setClipboardRetention(retention: ClipboardRetention) {
        clipboardVault.setRetention(retention)
        _uiState.update {
            it.copy(
                clipboardRetention = retention,
                selectedClipIds = clipboardVault.getSelectedIds(),
            )
        }
    }

    fun recordCopiedText(text: String) {
        if (_uiState.value.isIncognitoMode) return
        clipboardVault.add(text)
    }

    fun toggleClipSelection(id: String) {
        val updated = clipboardVault.toggleSelect(id)
        _uiState.update { it.copy(selectedClipIds = updated) }
    }

    fun pasteSelectedClips(separator: String = "\n") {
        val combined = clipboardVault.getCombinedSelectedText(separator) ?: return
        bridge.commitGeneratedText(combined, replaceSelection = true)
        clipboardVault.clearSelection()
        _uiState.update { it.copy(selectedClipIds = emptySet()) }
    }

    fun aiSummarizeSelectedClips() {
        val combined = clipboardVault.getCombinedSelectedText("\n---\n") ?: return
        runTaskWithText(AiTask.CUSTOM_PROMPT, combined, customInstruction = "Merge and summarize these clipboard snippets cleanly.")
    }

    fun sendCursorCommand(command: CursorCommand) {
        bridge.executeCursorCommand(command, extendSelection = _uiState.value.isSelectionMode)
    }

    fun getLiveMetrics(): TextMetrics {
        val snap = bridge.captureSnapshot()
        val text = snap.selectedText?.takeIf { it.isNotEmpty() } ?: snap.textBeforeCursor
        return PowerToolsEngine.analyzeText(text)
    }

    fun runCaseTransform(style: CaseStyle) {
        applyLocalTransform("Case:${style.label}") { PowerToolsEngine.transformCase(it, style) }
    }

    fun runMarkdownFormat(style: MarkdownStyle) {
        applyLocalTransform("MD:${style.label}") { PowerToolsEngine.formatMarkdown(it, style) }
    }

    fun runBullets(checklist: Boolean) {
        applyLocalTransform(if (checklist) "Checklist" else "Bullets") {
            PowerToolsEngine.toList(it, checklist)
        }
    }

    fun runRedactPii() {
        applyLocalTransform("RedactPII") { PowerToolsEngine.redactSecrets(it) }
    }

    fun runMathEval() {
        val snap = bridge.captureSnapshot()
        val target = snap.selectedText?.takeIf { it.isNotBlank() } ?: snap.textBeforeCursor.takeLast(64)
        val result = PowerToolsEngine.evaluateMath(target)
        if (result == null) {
            _uiState.update { it.copy(errorMessage = "No valid math expression found.") }
            return
        }
        bridge.commitGeneratedText(result, replaceSelection = !snap.selectedText.isNullOrBlank())
        history.record(target, result, "Math")
        syncHistoryFlags()
    }

    fun runTask(
        task: AiTask,
        tone: AiTone? = null,
        targetLanguage: String? = null,
        customInstruction: String? = null,
    ) {
        if (_uiState.value.isIncognitoMode) {
            _uiState.update {
                it.copy(errorMessage = "Incognito Mode is active. Disable it to run Cloud AI.")
            }
            return
        }
        val snapshot = bridge.captureSnapshot()
        lastWasSelectionReplace = !snapshot.selectedText.isNullOrBlank()
        pendingOriginalText = if (lastWasSelectionReplace) snapshot.selectedText.orEmpty() else snapshot.textBeforeCursor
        dispatchRequest(
            AiRequest(
                task = task,
                context = snapshot,
                tone = tone,
                targetLanguage = targetLanguage,
                customInstruction = customInstruction,
            )
        )
    }

    private fun runTaskWithText(
        task: AiTask,
        text: String,
        customInstruction: String? = null,
    ) {
        lastWasSelectionReplace = true
        pendingOriginalText = ""
        dispatchRequest(
            AiRequest(
                task = task,
                context = InputContextSnapshot(selectedText = text),
                customInstruction = customInstruction,
            )
        )
    }

    private fun dispatchRequest(request: AiRequest) {
        activeJob?.cancel()
        lastRequest = request
        _uiState.update {
            it.copy(
                isLoading = true,
                activeTask = request.task,
                previewText = null,
                errorMessage = null,
                isSensitiveFieldBlocked = false,
            )
        }
        activeJob = scope.launch {
            when (val result = router.execute(request)) {
                is AiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        previewText = result.text,
                        activeProvider = result.provider,
                        lastLatencyMs = result.latencyMs,
                        errorMessage = null,
                    )
                }
                is AiResult.Blocked -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        previewText = null,
                        isSensitiveFieldBlocked = true,
                        errorMessage = result.reason,
                    )
                }
                is AiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        previewText = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    private fun applyLocalTransform(label: String, transform: (String) -> String) {
        val snap = bridge.captureSnapshot()
        val replaceSel = !snap.selectedText.isNullOrBlank()
        val source = if (replaceSel) snap.selectedText.orEmpty() else snap.textBeforeCursor
        if (source.isBlank()) return
        val transformed = transform(source)
        bridge.commitGeneratedText(transformed, replaceSelection = replaceSel)
        history.record(source, transformed, label)
        syncHistoryFlags()
    }

    fun regenerate() {
        val req = lastRequest ?: return
        dispatchRequest(req)
    }

    fun acceptPreview() {
        val text = _uiState.value.previewText ?: return
        bridge.commitGeneratedText(text, replaceSelection = lastWasSelectionReplace)
        history.record(
            beforeText = pendingOriginalText,
            afterText = text,
            label = _uiState.value.activeTask?.name ?: "AI Edit",
        )
        dismiss()
    }

    fun undo() {
        val entry = history.undo() ?: return
        bridge.replaceRecentText(expectedCurrentText = entry.afterText, replacementText = entry.beforeText)
        syncHistoryFlags()
    }

    fun redo() {
        val entry = history.redo() ?: return
        bridge.replaceRecentText(expectedCurrentText = entry.beforeText, replacementText = entry.afterText)
        syncHistoryFlags()
    }

    fun pasteFromVault(text: String) {
        bridge.commitGeneratedText(text, replaceSelection = true)
    }

    fun dismiss() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            AiUiState(
                isToolbarExpanded = it.isToolbarExpanded,
                activePanel = it.activePanel,
                isSelectionMode = it.isSelectionMode,
                isIncognitoMode = it.isIncognitoMode,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                clipboardRetention = it.clipboardRetention,
                selectedClipIds = it.selectedClipIds,
            )
        }
    }

    private fun syncHistoryFlags() {
        _uiState.update {
            it.copy(
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
    }
}
