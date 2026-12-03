package dev.septante.ai.platform

internal data class HttpPostResponse(
    val statusCode: Int,
    val body: String,
)

internal expect class PlatformHttpClient() {
    suspend fun postJson(url: String, jsonBody: String): HttpPostResponse
}

internal expect fun currentTimeMillis(): Long
