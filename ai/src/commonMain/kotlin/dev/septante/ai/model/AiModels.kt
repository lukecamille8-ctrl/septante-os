package dev.septante.ai.model

import dev.septante.ai.clipboard.ClipboardRetention

/**
 * Supported AI operations triggered from the Septante keyboard bar or inline context.
 */
enum class AiTask {
    REWRITE,
    TONE_SHIFT,
    FIX_GRAMMAR,
    TRANSLATE,
    SMART_REPLY,
    AUTOCOMPLETE,
    VOICE_CLEANUP,
    CUSTOM_PROMPT,
}

/**
 * Target tone presets for rewriting or voice cleanup.
 */
enum class AiTone(val label: String, val instruction: String) {
    CASUAL("Casual", "natural, relaxed, and conversational"),
    CONCISE("Concise", "brief, direct, and free of filler"),
    PROFESSIONAL("Professional", "clear, polite, and business-appropriate"),
    FRIENDLY("Friendly", "warm, approachable, and encouraging"),
}

/**
 * Execution backend used to fulfill an AI request.
 */
enum class AiProviderType {
    CLOUD_GEMINI,
    ON_DEVICE,
}

/**
 * Routing preference configured in Septante AI Settings.
 */
enum class AiRoutingMode {
    HYBRID,
    CLOUD_ONLY,
    ON_DEVICE_ONLY,
}

/**
 * Active panel shown in the expanded Septante toolbar drawer.
 */
enum class KeyboardBarPanel {
    AI_ACTIONS,
    NAVIGATION_PAD,
    CLIPBOARD_VAULT,
    POWER_TOOLS,
}

/**
 * Minimal, sanitized text context extracted from Android InputConnection or iOS UITextDocumentProxy.
 */
data class InputContextSnapshot(
    val selectedText: String? = null,
    val textBeforeCursor: String = "",
    val textAfterCursor: String = "",
    val inputTypeFlags: Int = 0,
    val hintText: String? = null,
    val targetPackageName: String? = null,
)

/**
 * Request dispatched through [dev.septante.ai.router.AiRouter].
 */
data class AiRequest(
    val task: AiTask,
    val context: InputContextSnapshot,
    val tone: AiTone? = null,
    val targetLanguage: String? = null,
    val customInstruction: String? = null,
)

/**
 * Result returned by an [dev.septante.ai.provider.AiProvider].
 */
sealed interface AiResult {
    data class Success(
        val text: String,
        val provider: AiProviderType,
        val latencyMs: Long,
    ) : AiResult

    data class Blocked(
        val reason: String,
    ) : AiResult

    data class Error(
        val message: String,
        val cause: Throwable? = null,
    ) : AiResult
}

/**
 * Observable UI state for the Android Compose & SwiftUI expandable keyboard toolbars.
 */
data class AiUiState(
    val isToolbarExpanded: Boolean = false,
    val isLoading: Boolean = false,
    val activeTask: AiTask? = null,
    val previewText: String? = null,
    val activeProvider: AiProviderType? = null,
    val lastLatencyMs: Long? = null,
    val errorMessage: String? = null,
    val isSensitiveFieldBlocked: Boolean = false,
    val isIncognitoMode: Boolean = false,
    val activePanel: KeyboardBarPanel = KeyboardBarPanel.AI_ACTIONS,
    val isSelectionMode: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val clipboardRetention: ClipboardRetention = ClipboardRetention.ONE_HOUR,
    val selectedClipIds: Set<String> = emptySet(),
)
