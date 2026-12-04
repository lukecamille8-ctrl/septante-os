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

import java.util.Locale

/**
 * Local formatting previews: envelope-style address layout for a small fixed
 * country set, plain text to Markdown structuring, and aligned Markdown table
 * preview. No geocoding, validation or network access.
 */
object SeptanteMarkupTools {
    private data class AddressFields(
        val country: String,
        val name: String?,
        val street: String?,
        val locality: String?,
        val region: String?,
        val postal: String?,
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-address-format" -> formatAddress(source)
        "text-to-markdown" -> plainTextToMarkdown(source)
        "text-md-preview" -> markdownTablePreview(source)
        else -> null
    }

    fun usage(actionId: String): String? = when (actionId) {
        "text-address-format" ->
            "Usage: lines of country=<ISO code>, name=, street=, locality=, region=, postal=; " +
                "supported: US, GB, DE, FR, JP, CA, AU"
        else -> null
    }

    private fun formatAddress(source: String): String? {
        val fields = mutableMapOf<String, String>()
        source.lineSequence().map(String::trim).filter(String::isNotEmpty).forEach { line ->
            val separator = line.indexOfFirst { it == '=' || it == ':' }
            if (separator <= 0) return null
            val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
            val value = line.substring(separator + 1).trim()
            if (value.isEmpty()) return null
            fields[key] = value
        }
        val countryCode = fields["country"]?.uppercase(Locale.ROOT) ?: return null
        if (countryCode.length != 2) return null
        val parsed = AddressFields(
            country = countryCode,
            name = fields["name"],
            street = fields["street"],
            locality = fields["locality"] ?: fields["city"],
            region = fields["region"] ?: fields["state"],
            postal = fields["postal"] ?: fields["postcode"],
        )
        if (parsed.name == null && parsed.street == null && parsed.locality == null) return null
        val lines = when (countryCode) {
            "US", "CA", "AU" -> usStyle(parsed, countryCode)
            "GB" -> gbStyle(parsed)
            "DE", "FR" -> deStyle(parsed, countryCode)
            "JP" -> jpStyle(parsed)
            else -> return null
        }
        return lines.filter(String::isNotBlank).joinToString("\n")
    }

    private fun usStyle(fields: AddressFields, countryCode: String): List<String> {
        val localityLine = when {
            fields.locality != null && fields.region != null && fields.postal != null ->
                "${fields.locality}, ${fields.region} ${fields.postal}"
            fields.locality != null && fields.postal != null -> "${fields.locality} ${fields.postal}"
            else -> listOfNotNull(fields.locality, fields.region, fields.postal)
                .joinToString(" ").ifBlank { "" }
        }
        val result = mutableListOf(fields.name.orEmpty(), fields.street.orEmpty(), localityLine)
        if (countryCode != "US") result += countryName(countryCode)
        return result
    }

    private fun gbStyle(fields: AddressFields): List<String> = listOfNotNull(
        fields.name,
        fields.street,
        listOfNotNull(fields.locality, fields.region).joinToString(" ").ifBlank { null },
        fields.postal,
        countryName("GB"),
    )

    private fun deStyle(fields: AddressFields, countryCode: String): List<String> = listOfNotNull(
        fields.name,
        fields.street,
        listOfNotNull(fields.postal, fields.locality).joinToString(" ").ifBlank { null },
        countryName(countryCode),
    )

    private fun jpStyle(fields: AddressFields): List<String> = listOfNotNull(
        "〒${fields.postal.orEmpty()}".takeIf { !fields.postal.isNullOrBlank() },
        listOfNotNull(fields.region, fields.locality).joinToString(" ").ifBlank { null },
        fields.street,
        fields.name,
        countryName("JP"),
    )

    private fun countryName(code: String): String = when (code) {
        "US" -> "United States"
        "GB" -> "United Kingdom"
        "DE" -> "Germany"
        "FR" -> "France"
        "JP" -> "Japan"
        "CA" -> "Canada"
        "AU" -> "Australia"
        else -> code
    }

    private fun plainTextToMarkdown(source: String): String? {
        if (source.isBlank()) return null
        val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val output = mutableListOf<String>()
        var index = 0
        while (index < lines.size) {
            val line = lines[index].trimEnd()
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> {
                    if (output.isNotEmpty() && output.last().isNotEmpty()) output += ""
                }
                isMarkdownHeading(trimmed) -> {
                    if (output.isNotEmpty() && output.last().isNotEmpty()) output += ""
                    output += trimmed
                }
                setextMarker(lines, index) != null && bulletLine(trimmed) == null && numberedLine(trimmed) == null -> {
                    val marker = setextMarker(lines, index)!!
                    if (output.isNotEmpty() && output.last().isNotEmpty()) output += ""
                    output += (if (marker == "=") "# " else "## ") + trimmed
                    index++
                }
                bulletLine(trimmed) != null -> {
                    val last = output.lastOrNull()
                    if (last != null && last.isNotEmpty() && !isListItem(last)) output += ""
                    output += bulletLine(trimmed)!!
                }
                numberedLine(trimmed) != null -> {
                    val last = output.lastOrNull()
                    if (last != null && last.isNotEmpty() && !isListItem(last)) output += ""
                    output += numberedLine(trimmed)!!
                }
                else -> {
                    val paragraph = StringBuilder(trimmed)
                    while (index + 1 < lines.size) {
                        val next = lines[index + 1].trim()
                        if (next.isEmpty() || isMarkdownHeading(next) || setextMarker(lines, index + 1) != null ||
                            bulletLine(next) != null || numberedLine(next) != null
                        ) break
                        paragraph.append(' ').append(next)
                        index++
                    }
                    if (output.isNotEmpty() && output.last().isNotEmpty()) output += ""
                    output += paragraph.toString()
                }
            }
            index++
        }
        return output.joinToString("\n").trim().ifBlank { null }
    }

    private fun isListItem(line: String): Boolean =
        line.startsWith("- ") || Regex("""^\d{1,3}\. """).containsMatchIn(line)

    private fun isMarkdownHeading(line: String): Boolean =
        Regex("""^#{1,6}\s+\S""").containsMatchIn(line)

    private fun setextMarker(lines: List<String>, index: Int): String? {
        val next = lines.getOrNull(index + 1)?.trim() ?: return null
        return when {
            next.isNotEmpty() && next.all { it == '=' } -> "="
            next.isNotEmpty() && next.all { it == '-' } -> "-"
            else -> null
        }
    }

    private fun bulletLine(line: String): String? {
        val match = Regex("""^[-*+]\s+(\S.*)$""").find(line) ?: return null
        return "- ${match.groupValues[1].trim()}"
    }

    private fun numberedLine(line: String): String? {
        val match = Regex("""^(\d{1,3})[.)]\s+(\S.*)$""").find(line) ?: return null
        return "${match.groupValues[1]}. ${match.groupValues[2].trim()}"
    }

    private fun markdownTablePreview(source: String): String? {
        val rows = source.lineSequence()
            .map(String::trim)
            .filter { '|' in it }
            .map(::parseRow)
            .filter { row -> row.isNotEmpty() && row.any(String::isNotBlank) }
            .toList()
        if (rows.size < 2) return null
        val header = rows.first()
        val body = rows.drop(1).filterNot { row ->
            row.all { cell -> cell.matches(Regex(""":?-+-+:?""")) }
        }
        if (body.isEmpty()) return null
        val columnCount = maxOf(header.size, body.maxOf { it.size })
        val normalized = (listOf(header) + body).map { row ->
            (row + List(columnCount - row.size) { "" }).map { it.replace("<br>", " ").trim() }
        }
        val widths = IntArray(columnCount) { column -> normalized.maxOf { it[column].length } }
        val border = "+" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"
        val renderRow = { row: List<String> ->
            "|" + row.mapIndexed { column, cell -> " ${cell.padEnd(widths[column])} " }.joinToString("|") + "|"
        }
        val builder = StringBuilder(border)
        builder.append('\n').append(renderRow(normalized.first()))
        builder.append('\n').append(border)
        normalized.drop(1).forEach { builder.append('\n').append(renderRow(it)) }
        builder.append('\n').append(border)
        return builder.toString()
    }

    private fun parseRow(line: String): List<String> {
        val content = line.trim().removePrefix("|").removeSuffix("|")
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var index = 0
        while (index < content.length) {
            val char = content[index]
            when {
                char == '\\' && content.getOrNull(index + 1) == '|' -> {
                    cell.append('|')
                    index++
                }
                char == '|' -> {
                    cells += cell.toString().trim()
                    cell.setLength(0)
                }
                else -> cell.append(char)
            }
            index++
        }
        cells += cell.toString().trim()
        return cells
    }
}
