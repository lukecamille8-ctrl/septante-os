package dev.septante.ai.provider

import dev.septante.ai.model.AiProviderType
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.platform.currentTimeMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Local fallback [AiProvider] hook for Android AICore (Gemini Nano) or Apple Foundation Models.
 */
interface OnDeviceEngine {
    suspend fun isReady(): Boolean
    suspend fun infer(prompt: String): String
}

/**
 * Multiplatform on-device [AiProvider] delegating to an [OnDeviceEngine] when available.
 */
class OnDeviceProvider(
    private val engine: OnDeviceEngine? = null,
) : AiProvider {

    override val type: AiProviderType = AiProviderType.ON_DEVICE

    override suspend fun isAvailable(): Boolean = engine?.isReady() == true

    override suspend fun generate(request: AiRequest, prompt: String): AiResult {
        val activeEngine = engine
            ?: return AiResult.Error("No on-device AI engine is installed.")

        if (!activeEngine.isReady()) {
            return AiResult.Error("On-device AI engine is not ready.")
        }

        val startMs = currentTimeMillis()
        return try {
            val output = activeEngine.infer(prompt).trim()
            val latencyMs = (currentTimeMillis() - startMs).coerceAtLeast(0L)
            AiResult.Success(
                text = output,
                provider = type,
                latencyMs = latencyMs,
            )
        } catch (t: Throwable) {
            AiResult.Error("On-device inference failed: ${t.message ?: t::class.simpleName}", t)
        }
    }

    override fun generateStream(request: AiRequest, prompt: String): Flow<String> = flow {
        when (val result = generate(request, prompt)) {
            is AiResult.Success -> emit(result.text)
            is AiResult.Blocked -> Unit
            is AiResult.Error -> throw IllegalStateException(result.message, result.cause)
        }
    }
}
