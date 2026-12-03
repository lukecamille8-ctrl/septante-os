package dev.septante.ai

import dev.septante.ai.controller.AiController
import dev.septante.ai.controller.TextContextBridge
import dev.septante.ai.model.AiProviderType
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.model.AiTask
import dev.septante.ai.model.AiTone
import dev.septante.ai.model.InputContextSnapshot
import dev.septante.ai.provider.AiProvider
import dev.septante.ai.router.AiRouter
import dev.septante.ai.voice.VoiceCleanupUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AiControllerTest {

    private class FakeProvider(
        override val type: AiProviderType,
        private val output: String,
    ) : AiProvider {
        override suspend fun isAvailable(): Boolean = true
        override suspend fun generate(request: AiRequest, prompt: String): AiResult =
            AiResult.Success(output, type, 5)
        override fun generateStream(request: AiRequest, prompt: String): Flow<String> = emptyFlow()
    }

    private class FakeBridge(
        private val snapshot: InputContextSnapshot,
    ) : TextContextBridge {
        var committedText: String? = null
        var replacedSelection: Boolean? = null

        override fun captureSnapshot(): InputContextSnapshot = snapshot
        override fun commitGeneratedText(text: String, replaceSelection: Boolean) {
            committedText = text
            replacedSelection = replaceSelection
        }
    }

    @Test
    fun `runTask updates previewText and acceptPreview commits to bridge`() = runTest {
        val router = AiRouter(
            cloudProvider = FakeProvider(AiProviderType.CLOUD_GEMINI, "Polished text."),
            onDeviceProvider = FakeProvider(AiProviderType.ON_DEVICE, "Local text."),
        )
        val bridge = FakeBridge(InputContextSnapshot(selectedText = "polished text"))
        val controller = AiController(router, bridge, TestScope(testScheduler))

        controller.runTask(AiTask.REWRITE)
        advanceUntilIdle()

        val state = controller.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Polished text.", state.previewText)
        assertEquals(AiProviderType.CLOUD_GEMINI, state.activeProvider)

        controller.acceptPreview()
        assertEquals("Polished text.", bridge.committedText)
        assertEquals(true, bridge.replacedSelection)
        assertNull(controller.uiState.value.previewText)
    }

    @Test
    fun `sensitive field sets isSensitiveFieldBlocked`() = runTest {
        val router = AiRouter(
            cloudProvider = FakeProvider(AiProviderType.CLOUD_GEMINI, "nope"),
            onDeviceProvider = FakeProvider(AiProviderType.ON_DEVICE, "nope"),
        )
        val bridge = FakeBridge(InputContextSnapshot(inputTypeFlags = 0x00000081))
        val controller = AiController(router, bridge, TestScope(testScheduler))

        controller.runTask(AiTask.FIX_GRAMMAR)
        advanceUntilIdle()

        assertTrue(controller.uiState.value.isSensitiveFieldBlocked)
        assertNull(controller.uiState.value.previewText)
    }

    @Test
    fun `voice cleanup rejects empty transcript and processes valid transcript`() = runTest {
        val router = AiRouter(
            cloudProvider = FakeProvider(AiProviderType.CLOUD_GEMINI, "Let's meet at 3 PM."),
            onDeviceProvider = FakeProvider(AiProviderType.ON_DEVICE, "Let's meet at 3 PM."),
        )
        val useCase = VoiceCleanupUseCase(router)

        assertIs<AiResult.Error>(useCase("   "))
        val ok = assertIs<AiResult.Success>(useCase("um lets meet at uh 3 pm", AiTone.CONCISE))
        assertEquals("Let's meet at 3 PM.", ok.text)
    }
}
