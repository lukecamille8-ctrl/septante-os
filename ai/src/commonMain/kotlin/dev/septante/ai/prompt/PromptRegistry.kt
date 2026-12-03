package dev.septante.ai.prompt

import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiTask

/**
 * Saved user prompt preset shown as a quick-action chip in the Septante AI bar.
 */
data class CustomPromptPreset(
    val id: String,
    val title: String,
    val instruction: String,
)

/**
 * Builds deterministic system/user prompts for each [AiTask] and manages custom presets.
 */
class PromptRegistry(
    initialPresets: List<CustomPromptPreset> = defaultPresets(),
) {
    private val presets = initialPresets.toMutableList()

    fun getPresets(): List<CustomPromptPreset> = presets.toList()

    fun addPreset(preset: CustomPromptPreset) {
        presets.removeAll { it.id == preset.id }
        presets.add(preset)
    }

    fun removePreset(id: String) {
        presets.removeAll { it.id == id }
    }

    /**
     * Constructs a concise prompt instructing the model to return only the final keyboard text.
     */
    fun buildPrompt(request: AiRequest): String {
        val targetText = request.context.selectedText?.takeIf { it.isNotBlank() }
            ?: request.context.textBeforeCursor

        val directive = when (request.task) {
            AiTask.REWRITE -> "Rewrite the text clearly while preserving its original meaning."
            AiTask.TONE_SHIFT -> {
                val toneDesc = request.tone?.instruction ?: "clear and natural"
                "Rewrite the text so the tone is $toneDesc."
            }
            AiTask.FIX_GRAMMAR -> "Fix spelling, grammar, and punctuation errors without changing the tone."
            AiTask.TRANSLATE -> {
                val lang = request.targetLanguage?.takeIf { it.isNotBlank() } ?: "English"
                "Translate the text into $lang."
            }
            AiTask.SMART_REPLY -> "Suggest 1 concise, natural reply based on the context."
            AiTask.AUTOCOMPLETE -> "Continue the text naturally with the next short phrase (at most 12 words)."
            AiTask.VOICE_CLEANUP -> {
                val toneClause = request.tone?.let { " Apply a ${it.instruction} tone." }.orEmpty()
                "Clean up this voice dictation transcript: remove filler words, fix punctuation, and format cleanly.$toneClause"
            }
            AiTask.CUSTOM_PROMPT -> {
                request.customInstruction?.takeIf { it.isNotBlank() }
                    ?: "Improve the text."
            }
        }

        return buildString {
            appendLine("You are Septante, an inline mobile keyboard assistant.")
            appendLine("Return ONLY the resulting text with no quotes, markdown fences, or explanations.")
            appendLine("Task: $directive")
            appendLine()
            append("Text:\n$targetText")
        }
    }

    companion object {
        fun defaultPresets(): List<CustomPromptPreset> = listOf(
            CustomPromptPreset("summarize", "Summarize", "Summarize this in 1-2 short sentences."),
            CustomPromptPreset("bulletize", "Bullets", "Convert this into concise bullet points."),
            CustomPromptPreset("polite", "Polite", "Make this polite and diplomatic."),
        )
    }
}
