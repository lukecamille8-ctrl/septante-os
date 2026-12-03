package dev.septante.ai.router

import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.model.AiRoutingMode
import dev.septante.ai.prompt.PromptRegistry
import dev.septante.ai.provider.AiProvider
import dev.septante.ai.security.ContextSanitizer

/**
 * Routes [AiRequest]s across cloud and on-device providers while enforcing sensitive-field guards.
 */
class AiRouter(
    private val cloudProvider: AiProvider,
    private val onDeviceProvider: AiProvider,
    private val promptRegistry: PromptRegistry = PromptRegistry(),
    private val routingModeProvider: () -> AiRoutingMode = { AiRoutingMode.HYBRID },
) {
    /**
     * Sanitizes context, selects the best available provider for the current [AiRoutingMode],
     * and falls back from cloud to on-device in [AiRoutingMode.HYBRID] when needed.
     */
    suspend fun execute(request: AiRequest): AiResult {
        if (ContextSanitizer.isSensitiveField(request.context)) {
            return AiResult.Blocked("AI is disabled in password, PIN, or OTP fields.")
        }

        val sanitizedRequest = request.copy(
            context = ContextSanitizer.trimContext(request.context),
        )
        val prompt = promptRegistry.buildPrompt(sanitizedRequest)

        return when (routingModeProvider()) {
            AiRoutingMode.CLOUD_ONLY -> executeSingle(cloudProvider, sanitizedRequest, prompt)
            AiRoutingMode.ON_DEVICE_ONLY -> executeSingle(onDeviceProvider, sanitizedRequest, prompt)
            AiRoutingMode.HYBRID -> executeHybrid(sanitizedRequest, prompt)
        }
    }

    private suspend fun executeSingle(
        provider: AiProvider,
        request: AiRequest,
        prompt: String,
    ): AiResult {
        if (!provider.isAvailable()) {
            return AiResult.Error("${provider.type} provider is unavailable.")
        }
        return provider.generate(request, prompt)
    }

    private suspend fun executeHybrid(request: AiRequest, prompt: String): AiResult {
        if (cloudProvider.isAvailable()) {
            val cloudResult = cloudProvider.generate(request, prompt)
            if (cloudResult is AiResult.Success) {
                return cloudResult
            }
            if (onDeviceProvider.isAvailable()) {
                return onDeviceProvider.generate(request, prompt)
            }
            return cloudResult
        }

        if (onDeviceProvider.isAvailable()) {
            return onDeviceProvider.generate(request, prompt)
        }

        return AiResult.Error("No AI provider is currently available.")
    }
}
