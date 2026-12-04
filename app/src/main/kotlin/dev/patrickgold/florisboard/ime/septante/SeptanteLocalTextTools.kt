/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.septante

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Base64
import java.util.Locale
import java.util.UUID

object SeptanteLocalTextTools {
    private val json = Json { prettyPrint = true }
    private val emailPattern = Regex("""[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}""", RegexOption.IGNORE_CASE)
    private val urlPattern = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val phonePattern = Regex("""(?<!\w)\+?\d[\d ().-]{5,}\d(?!\w)""")
    private val wordPattern = Regex("""[\p{L}\p{N}][\p{L}\p{N}\p{M}]*(?:['’][\p{L}\p{N}][\p{L}\p{N}\p{M}]*)*""")
    private val trackingKeys = setOf("fbclid", "gclid", "dclid", "msclkid", "mc_cid", "mc_eid")

    fun execute(actionId: String, source: String): String? {
        if (source.length > SeptanteTextLimits.MAX_TEXT_LENGTH) return null
        return when (actionId) {
            "text-analyze" -> analyze(source)
            "text-deduplicate-lines" -> deduplicateLines(source)
            "text-sort-lines" -> sortLines(source, ascending = true)
            "text-sort-lines-desc" -> sortLines(source, ascending = false)
            "text-deduplicate-words" -> deduplicateWords(source)
            "text-slug" -> slug(source)
            "text-extract-emails" -> extract(emailPattern, source)
            "text-extract-urls" -> extract(urlPattern, source).lineSequence()
                .map { it.trimEnd('.', ',', ';', ':', '!', '?', ')', ']') }
                .filter(String::isNotEmpty)
                .distinct()
                .joinToString("\n")
            "text-extract-phones" -> extract(phonePattern, source)
            "text-json-format" -> formatJson(source)
            "text-markdown-plain" -> markdownToPlainText(source)
            "text-remove-tracking" -> removeTrackingParameters(source)
            "text-base64-encode" -> Base64.getEncoder().encodeToString(source.toByteArray(StandardCharsets.UTF_8))
            "text-base64-decode" -> decodeBase64(source)
            "text-url-encode" -> URLEncoder.encode(source, StandardCharsets.UTF_8.name())
            "text-url-decode" -> decodeUrl(source)
            "text-sha256" -> sha256(source)
            "text-uuid" -> UUID.randomUUID().toString()
            else -> SeptanteLocalConversions.execute(actionId, source)
                ?: SeptanteLocalDateTimeTools.execute(actionId, source)
                ?: SeptanteLocalFormatConverters.execute(actionId, source)
                ?: SeptanteLocalDataFormats.execute(actionId, source)
                ?: SeptanteUnicodeTools.execute(actionId, source)
                ?: SeptanteLocalPreviewTools.execute(actionId, source)
                ?: SeptanteDeveloperTools.execute(actionId, source)
                ?: SeptanteMarkupTools.execute(actionId, source)
        }?.takeIf { it.length <= SeptanteTextLimits.MAX_TEXT_LENGTH }
    }

    fun usage(actionId: String): String? =
        SeptanteLocalPreviewTools.usage(actionId)
            ?: SeptanteDeveloperTools.usage(actionId)
            ?: SeptanteMarkupTools.usage(actionId)
            ?: SeptanteLocalFormatConverters.usage(actionId)

    private fun analyze(source: String): String {
        val trimmed = source.trim()
        val words = wordPattern.findAll(source).count()
        val characters = source.codePointCount(0, source.length)
        val lines = if (source.isEmpty()) 0 else source.count { it == '\n' } + 1
        val paragraphs = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("""\R\s*\R""")).count(String::isNotBlank)
        val sentences = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("""(?<=[.!?])\s+""")).count(String::isNotBlank)
        val bytes = source.toByteArray(StandardCharsets.UTF_8).size
        return "Words: $words\nCharacters (Unicode code points): $characters\nLines: $lines\n" +
            "Sentences (heuristic): $sentences\nParagraphs: $paragraphs\nUTF-8 bytes: $bytes"
    }

    private fun deduplicateLines(source: String): String =
        source.split('\n').distinct().joinToString("\n")

    private fun sortLines(source: String, ascending: Boolean): String {
        val lines = source.split('\n').withIndex()
        val sorted = if (ascending) {
            lines.sortedWith(compareBy<IndexedValue<String>> { it.value.lowercase(Locale.ROOT) }.thenBy { it.index })
        } else {
            lines.sortedWith(compareByDescending<IndexedValue<String>> { it.value.lowercase(Locale.ROOT) }.thenBy { it.index })
        }
        return sorted
            .joinToString("\n") { it.value }
    }

    private fun deduplicateWords(source: String): String {
        val seen = mutableSetOf<String>()
        return wordPattern.findAll(source)
            .map { it.value }
            .filter { seen.add(it.lowercase(Locale.ROOT)) }
            .joinToString(" ")
    }

    private fun slug(source: String): String {
        val normalized = Normalizer.normalize(source.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
            .replace(Regex("""\p{M}+"""), "")
        return normalized.replace(Regex("""[^\p{L}\p{N}]+"""), "-").trim('-')
    }

    private fun extract(pattern: Regex, source: String): String =
        pattern.findAll(source).map { it.value }.distinct().joinToString("\n")

    private fun formatJson(source: String): String? = try {
        json.encodeToString(JsonElement.serializer(), json.parseToJsonElement(source))
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun markdownToPlainText(source: String): String = source
        .replace(Regex("""!\[([^\]]*)]\([^)]+\)"""), "$1")
        .replace(Regex("""\[([^\]]+)]\(([^)]+)\)"""), "$1 ($2)")
        .replace(Regex("""^[ \t]{0,3}#{1,6}[ \t]+""", RegexOption.MULTILINE), "")
        .replace(Regex("""^[ \t]*[-*+][ \t]+""", RegexOption.MULTILINE), "")
        .replace(Regex("""^[ \t]*\d+[.)][ \t]+""", RegexOption.MULTILINE), "")
        .replace(Regex("""^[ \t]*>[ \t]?""", RegexOption.MULTILINE), "")
        .replace(Regex("""[*_~`]"""), "")
        .trim()

    private fun removeTrackingParameters(source: String): String? {
        return try {
            val uri = URI(source.trim())
            if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https") || uri.rawAuthority == null) {
                null
            } else {
                val query = uri.rawQuery
                if (query == null) {
                    uri.toASCIIString()
                } else {
                    val kept = query.split('&').filter { parameter ->
                        val key = parameter.substringBefore('=')
                        val decoded = URLDecoder.decode(key, StandardCharsets.UTF_8.name()).lowercase(Locale.ROOT)
                        !decoded.startsWith("utm_") && decoded !in trackingKeys
                    }
                    val base = uri.toASCIIString().substringBefore('?').substringBefore('#')
                    val fragment = uri.rawFragment?.let { "#$it" }.orEmpty()
                    base + if (kept.isEmpty()) fragment else "?${kept.joinToString("&")}$fragment"
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase64(source: String): String? = try {
        String(Base64.getDecoder().decode(source.trim()), StandardCharsets.UTF_8)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun decodeUrl(source: String): String? = try {
        URLDecoder.decode(source, StandardCharsets.UTF_8.name())
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun sha256(source: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(source.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
