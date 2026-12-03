package dev.septante.ai.provider

import dev.septante.ai.model.AiProviderType
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction over cloud (Gemini) and on-device (AICore / local LLM) inference engines.
 */
interface AiProvider {
    val type: AiProviderType

    /**
     * Whether this provider is currently configured and ready to accept requests.
     */
    suspend fun isAvailable(): Boolean

    /**
     * Executes [request] with the rendered [prompt] and returns the complete result.
     */
    suspend fun generate(request: AiRequest, prompt: String): AiResult

    /**
     * Streams partial text chunks as they arrive, useful for inline preview in the Smartbar.
     */
    fun generateStream(request: AiRequest, prompt: String): Flow<String>
}
