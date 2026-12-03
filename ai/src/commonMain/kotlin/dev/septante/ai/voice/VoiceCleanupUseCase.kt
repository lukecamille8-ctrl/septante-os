package dev.septante.ai.voice

import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.model.AiTask
import dev.septante.ai.model.AiTone
import dev.septante.ai.model.InputContextSnapshot
import dev.septante.ai.router.AiRouter

/**
 * Cleans up raw speech-to-text transcripts by removing filler words, fixing punctuation,
 * and optionally applying a target [AiTone].
 */
class VoiceCleanupUseCase(
    private val router: AiRouter,
) {
    suspend operator fun invoke(
        rawTranscript: String,
        tone: AiTone? = null,
        inputTypeFlags: Int = 0,
    ): AiResult {
        val trimmed = rawTranscript.trim()
        if (trimmed.isEmpty()) {
            return AiResult.Error("Transcript is empty.")
        }

        return router.execute(
            AiRequest(
                task = AiTask.VOICE_CLEANUP,
                context = InputContextSnapshot(
                    selectedText = trimmed,
                    inputTypeFlags = inputTypeFlags,
                ),
                tone = tone,
            )
        )
    }
}
