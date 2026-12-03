package dev.septante.ai

import dev.septante.ai.model.AiProviderType
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.model.AiRoutingMode
import dev.septante.ai.model.AiTask
import dev.septante.ai.model.AiTone
import dev.septante.ai.model.InputContextSnapshot
import dev.septante.ai.prompt.PromptRegistry
import dev.septante.ai.provider.AiProvider
import dev.septante.ai.router.AiRouter
import dev.septante.ai.security.ContextSanitizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AiRouterTest {

    private class FakeProvider(
        override val type: AiProviderType,
        private val available: Boolean,
        private val result: AiResult,
    ) : AiProvider {
        override suspend fun isAvailable(): Boolean = available
        override suspend fun generate(request: AiRequest, prompt: String): AiResult = result
        override fun generateStream(request: AiRequest, prompt: String): Flow<String> = emptyFlow()
    }

    @Test
    fun `blocks password and otp fields`() = runTest {
        val passwordSnapshot = InputContextSnapshot(
            textBeforeCursor = "my-secret",
            inputTypeFlags = 0x00000081, // TYPE_CLASS_TEXT | TYPE_TEXT_VARIATION_PASSWORD
        )
        val otpSnapshot = InputContextSnapshot(
            textBeforeCursor = "123456",
            hintText = "Enter 6-digit OTP code",
        )

        val router = AiRouter(
            cloudProvider = FakeProvider(AiProviderType.CLOUD_GEMINI, true, AiResult.Success("ok", AiProviderType.CLOUD_GEMINI, 1)),
            onDeviceProvider = FakeProvider(AiProviderType.ON_DEVICE, true, AiResult.Success("ok", AiProviderType.ON_DEVICE, 1)),
        )

        assertIs<AiResult.Blocked>(router.execute(AiRequest(AiTask.REWRITE, passwordSnapshot)))
        assertIs<AiResult.Blocked>(router.execute(AiRequest(AiTask.REWRITE, otpSnapshot)))
    }

    @Test
    fun `hybrid mode falls back to on-device when cloud errors`() = runTest {
        val router = AiRouter(
            cloudProvider = FakeProvider(AiProviderType.CLOUD_GEMINI, true, AiResult.Error("timeout")),
            onDeviceProvider = FakeProvider(AiProviderType.ON_DEVICE, true, AiResult.Success("local fix", AiProviderType.ON_DEVICE, 12)),
            routingModeProvider = { AiRoutingMode.HYBRID },
        )

        val result = router.execute(
            AiRequest(
                task = AiTask.FIX_GRAMMAR,
                context = InputContextSnapshot(selectedText = "i has a pen"),
            )
        )

        val success = assertIs<AiResult.Success>(result)
        assertEquals("local fix", success.text)
        assertEquals(AiProviderType.ON_DEVICE, success.provider)
    }

    @Test
    fun `prompt registry includes tone and target language`() {
        val registry = PromptRegistry()
        val tonePrompt = registry.buildPrompt(
            AiRequest(
                task = AiTask.TONE_SHIFT,
                context = InputContextSnapshot(selectedText = "send me the file asap"),
                tone = AiTone.PROFESSIONAL,
            )
        )
        assertTrue(tonePrompt.contains("business-appropriate"))

        val translatePrompt = registry.buildPrompt(
            AiRequest(
                task = AiTask.TRANSLATE,
                context = InputContextSnapshot(selectedText = "Hello world"),
                targetLanguage = "French",
            )
        )
        assertTrue(translatePrompt.contains("French"))
    }

    @Test
    fun `trimContext bounds text length`() {
        val longText = "a".repeat(3000)
        val trimmed = ContextSanitizer.trimContext(
            InputContextSnapshot(textBeforeCursor = longText),
            maxChars = 300,
        )
        assertTrue(trimmed.textBeforeCursor.length <= 200)
    }
}
