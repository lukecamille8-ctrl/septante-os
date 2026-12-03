package dev.septante.ai.provider

import dev.septante.ai.model.AiProviderType
import dev.septante.ai.model.AiRequest
import dev.septante.ai.model.AiResult
import dev.septante.ai.platform.PlatformHttpClient
import dev.septante.ai.platform.currentTimeMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Multiplatform cloud [AiProvider] backed by the Google Gemini REST API (`generateContent`).
 */
class GeminiCloudProvider(
    private val apiKeyProvider: () -> String?,
    private val modelName: String = DEFAULT_MODEL,
) : AiProvider {

    private val httpClient = PlatformHttpClient()

    override val type: AiProviderType = AiProviderType.CLOUD_GEMINI

    override suspend fun isAvailable(): Boolean = !apiKeyProvider().isNullOrBlank()

    override suspend fun generate(request: AiRequest, prompt: String): AiResult {
        val apiKey = apiKeyProvider()?.takeIf { it.isNotBlank() }
            ?: return AiResult.Error("Gemini API key is not configured.")

        val startMs = currentTimeMillis()
        return try {
            val body = buildRequestJson(prompt)
            val endpoint = "$BASE_URL/models/$modelName:generateContent?key=$apiKey"
            val response = httpClient.postJson(endpoint, body)
            val latencyMs = (currentTimeMillis() - startMs).coerceAtLeast(0L)

            if (response.statusCode !in 200..299) {
                return AiResult.Error(
                    "Gemini API returned HTTP ${response.statusCode}: ${response.body}"
                )
            }

            val extracted = extractCandidateText(response.body)
                ?: return AiResult.Error("Gemini API response did not contain candidate text.")

            AiResult.Success(
                text = extracted.trim(),
                provider = type,
                latencyMs = latencyMs,
            )
        } catch (t: Throwable) {
            AiResult.Error("Gemini request failed: ${t.message ?: t::class.simpleName}", t)
        }
    }

    override fun generateStream(request: AiRequest, prompt: String): Flow<String> = flow {
        when (val result = generate(request, prompt)) {
            is AiResult.Success -> emit(result.text)
            is AiResult.Blocked -> Unit
            is AiResult.Error -> throw IllegalStateException(result.message, result.cause)
        }
    }

    internal fun buildRequestJson(prompt: String): String {
        val escaped = escapeJson(prompt)
        return """{"contents":[{"parts":[{"text":"$escaped"}]}]}"""
    }

    internal fun extractCandidateText(json: String): String? {
        val marker = "\"text\""
        val keyIdx = json.indexOf(marker)
        if (keyIdx == -1) return null
        val colonIdx = json.indexOf(':', keyIdx + marker.length)
        if (colonIdx == -1) return null
        val startQuote = json.indexOf('"', colonIdx + 1)
        if (startQuote == -1) return null

        val sb = StringBuilder()
        var i = startQuote + 1
        while (i < json.length) {
            val c = json[i]
            if (c == '\\' && i + 1 < json.length) {
                when (val next = json[i + 1]) {
                    '"', '\\', '/' -> sb.append(next)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else if (c == '"') {
                return sb.toString()
            } else {
                sb.append(c)
                i++
            }
        }
        return null
    }

    private fun escapeJson(value: String): String = buildString(value.length + 16) {
        for (c in value) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    }
}
