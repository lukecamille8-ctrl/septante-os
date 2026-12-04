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

import java.io.IOException
import java.io.StringReader
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerException
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.xml.sax.InputSource
import org.xml.sax.SAXException

object SeptanteLocalDataFormats {
    private const val ACCESS_EXTERNAL_DTD = "http://javax.xml.XMLConstants/property/accessExternalDTD"
    private const val ACCESS_EXTERNAL_SCHEMA = "http://javax.xml.XMLConstants/property/accessExternalSchema"
    private const val ACCESS_EXTERNAL_STYLESHEET = "http://javax.xml.XMLConstants/property/accessExternalStylesheet"

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-csv-table" -> csvToMarkdownTable(source)
        "text-table-csv" -> markdownTableToCsv(source)
        "text-xml-format" -> formatXml(source)
        else -> null
    }

    private fun formatXml(source: String): String? {
        val document = try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                isExpandEntityReferences = false
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setAttribute(ACCESS_EXTERNAL_DTD, "")
                setAttribute(ACCESS_EXTERNAL_SCHEMA, "")
            }
            factory.newDocumentBuilder().parse(InputSource(StringReader(source)))
        } catch (_: ParserConfigurationException) {
            return null
        } catch (_: SAXException) {
            return null
        } catch (_: IOException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        return try {
            val transformerFactory = TransformerFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setAttribute(ACCESS_EXTERNAL_DTD, "")
                setAttribute(ACCESS_EXTERNAL_STYLESHEET, "")
            }
            val writer = StringWriter()
            val transformer = transformerFactory.newTransformer().apply {
                setOutputProperty(OutputKeys.INDENT, "yes")
                setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
            }
            transformer.transform(DOMSource(document), StreamResult(writer))
            writer.toString()
        } catch (_: TransformerException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun csvToMarkdownTable(source: String): String? {
        val rows = parseCsv(source) ?: return null
        if (rows.isEmpty()) return ""
        val columnCount = rows.maxOf { it.size }
        val normalized = rows.map { row -> (row + List(columnCount - row.size) { "" }).map(::escapeMarkdownCell) }
        val separator = List(columnCount) { "---" }
        return (listOf(normalized.first(), separator) + normalized.drop(1))
            .joinToString("\n") { row -> "| ${row.joinToString(" | ")} |" }
    }

    private fun parseCsv(source: String): List<List<String>>? {
        if (source.isEmpty()) return emptyList()
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var quoteClosed = false
        var index = 0

        fun endField() {
            row += field.toString()
            field.setLength(0)
            fieldStarted = false
            quoteClosed = false
        }

        fun endRow() {
            endField()
            rows += row
            row = mutableListOf()
        }

        while (index < source.length) {
            val char = source[index]
            if (inQuotes) {
                when {
                    char == '"' && source.getOrNull(index + 1) == '"' -> {
                        field.append('"')
                        index++
                    }
                    char == '"' -> {
                        inQuotes = false
                        quoteClosed = true
                    }
                    else -> field.append(char)
                }
            } else {
                when {
                    quoteClosed && char == ',' -> endField()
                    quoteClosed && (char == '\r' || char == '\n') -> {
                        endRow()
                        if (char == '\r' && source.getOrNull(index + 1) == '\n') index++
                    }
                    quoteClosed -> return null
                    char == '"' && !fieldStarted && field.isEmpty() -> {
                        inQuotes = true
                        fieldStarted = true
                    }
                    char == '"' -> return null
                    char == ',' -> endField()
                    char == '\r' || char == '\n' -> {
                        endRow()
                        if (char == '\r' && source.getOrNull(index + 1) == '\n') index++
                    }
                    else -> {
                        field.append(char)
                        fieldStarted = true
                    }
                }
            }
            index++
        }
        if (inQuotes) return null
        if (row.isNotEmpty() || field.isNotEmpty() || fieldStarted || quoteClosed) endRow()
        return rows
    }

    private fun markdownTableToCsv(source: String): String? {
        val rows = source.lineSequence()
            .filter { it.contains('|') }
            .map(::parseMarkdownRow)
            .toList()
            .filterNot { row -> row.isNotEmpty() && row.all { it.matches(Regex(""":?-{3,}:?""")) } }
        if (rows.isEmpty()) return null
        val columnCount = rows.maxOf { it.size }
        return rows.joinToString("\n") { row ->
            (row + List(columnCount - row.size) { "" })
                .joinToString(",") { cell -> escapeCsvCell(cell.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")) }
        }
    }

    private fun parseMarkdownRow(line: String): List<String> {
        val trimmed = line.trim()
        val content = trimmed.removePrefix("|").removeSuffix("|")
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

    private fun escapeMarkdownCell(value: String): String =
        value.replace("|", "\\|")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace("\n", "<br>")

    private fun escapeCsvCell(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
