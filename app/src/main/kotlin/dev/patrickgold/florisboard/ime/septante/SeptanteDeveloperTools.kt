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
 * Local developer-facing previews: SQL formatting, log formatting, stack trace
 * summarizing and static shell/SQL risk scans. Everything runs on-device on the
 * current preview text only; nothing is executed and nothing is transmitted.
 */
object SeptanteDeveloperTools {
    private val sqlKeywords = setOf(
        "select", "from", "where", "group", "by", "order", "having", "limit", "offset",
        "insert", "into", "values", "update", "set", "delete", "join", "left", "right",
        "inner", "outer", "full", "cross", "on", "and", "or", "not", "in", "is", "null",
        "as", "distinct", "union", "all", "exists", "between", "like", "asc", "desc",
        "create", "table", "drop", "alter", "add", "primary", "key", "foreign", "references",
        "with", "case", "when", "then", "else", "end",
    )
    private val clauseStarters = setOf(
        "select", "from", "where", "group", "order", "having", "limit", "offset",
        "insert", "values", "update", "delete", "join", "left", "right", "inner",
        "outer", "full", "cross", "union", "with",
    )

    private val levelPattern = Regex("""\b(TRACE|DEBUG|INFO|INFORMATION|WARN|WARNING|ERROR|FATAL|SEVERE)\b""")
    private val isoTimestampPattern = Regex(
        """^\s*(\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:?\d{2})?)""",
    )
    private val logcatPattern = Regex(
        """^\s*(\d{2}-\d{2} \d{2}:\d{2}:\d{2}\.\d{3})\s+([VDIWEF])/[^(]*\((\d+)\)\s*:\s*(.*)$""",
    )

    private val shellDangerPatterns = listOf(
        "recursive delete without a path guard" to Regex("""\brm\s+-[a-zA-Z]*[rR][a-zA-Z]*f|\brm\s+-[a-zA-Z]*f[a-zA-Z]*[rR]""", RegexOption.IGNORE_CASE),
        "pipe-to-shell download" to Regex("""\b(?:curl|wget)\b[^|\n]*\|\s*(?:sudo\s+)?(?:ba|z|k)?sh\b""", RegexOption.IGNORE_CASE),
        "privilege escalation via sudo" to Regex("""\bsudo\s+""", RegexOption.IGNORE_CASE),
        "overbroad chmod" to Regex("""\bchmod\s+(?:-[a-zA-Z]+\s+)*(?:777|a\+rwx)\b""", RegexOption.IGNORE_CASE),
        "writes to a raw device node" to Regex(""">\s*/dev/(?:sd|hd|nvme|mmcblk)""", RegexOption.IGNORE_CASE),
        "shell history clearing" to Regex("""\bhistory\s+-c\b|\bunset\s+HISTFILE\b""", RegexOption.IGNORE_CASE),
        "eval of dynamic input" to Regex("""\beval\s+""", RegexOption.IGNORE_CASE),
        "credential file access" to Regex("""(?:/etc/(?:passwd|shadow|ssh)|\.ssh/id_|\.aws/credentials|\.netrc)""", RegexOption.IGNORE_CASE),
        "package uninstallation" to Regex("""\b(?:apt(?:-get)?|yum|dnf|pacman|brew)\s+(?:remove|purge|uninstall)\b""", RegexOption.IGNORE_CASE),
    )

    private val sqlInjectionPatterns = listOf(
        "string-concatenated SQL" to Regex("""["'][^"\n]*(?:SELECT|INSERT|UPDATE|DELETE)[^"\n]*["']\s*\+|\+\s*["'][^"\n]*(?:SELECT|INSERT|UPDATE|DELETE)""", RegexOption.IGNORE_CASE),
        "union-based injection shape" to Regex("""\bUNION\s+(?:ALL\s+)?SELECT\b""", RegexOption.IGNORE_CASE),
        "tautology condition" to Regex("""\bOR\s+'?\d+'?\s*=\s*'?\d+'?""", RegexOption.IGNORE_CASE),
        "comment-terminated injection" to Regex("""(?:--|/\*)\s*$""", RegexOption.MULTILINE),
        "stacked statement separator" to Regex(""";\s*(?:DROP|DELETE|UPDATE|INSERT)\b""", RegexOption.IGNORE_CASE),
        "sleep/benchmark time probe" to Regex("""\b(?:SLEEP|BENCHMARK)\s*\(""", RegexOption.IGNORE_CASE),
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-sql-format" -> formatSql(source)
        "text-log-format" -> formatLog(source)
        "text-stack-trace" -> summarizeStackTrace(source)
        "text-shell-safety" -> scanShell(source)
        "text-sql-injection" -> scanSqlInjection(source)
        else -> null
    }

    fun usage(actionId: String): String? = when (actionId) {
        "text-sql-format" -> "Usage: paste a single SQL statement; comments and string literals are preserved"
        "text-log-format" -> "Usage: paste log lines with an ISO timestamp or logcat prefix on each line"
        "text-stack-trace" -> "Usage: paste a Java/Android or Python stack trace"
        "text-shell-safety" -> "Usage: paste a shell command or script to scan"
        "text-sql-injection" -> "Usage: paste SQL text or application code containing SQL"
        else -> null
    }

    private fun formatSql(source: String): String? {
        val statements = splitStatements(source) ?: return null
        if (statements.none { containsKeyword(it) }) return null
        return statements.joinToString(";\n") { formatStatement(it) } + if (source.trimEnd().endsWith(";")) ";" else ""
    }

    private fun splitStatements(source: String): List<String>? {
        val statements = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        var quote: Char? = null
        while (index < source.length) {
            val char = source[index]
            when {
                quote != null -> {
                    current.append(char)
                    if (char == quote) quote = null
                }
                char == '\'' || char == '"' || char == '`' -> {
                    quote = char
                    current.append(char)
                }
                char == '-' && source.getOrNull(index + 1) == '-' -> {
                    while (index < source.length && source[index] != '\n') {
                        current.append(source[index])
                        index++
                    }
                    continue
                }
                char == '/' && source.getOrNull(index + 1) == '*' -> {
                    current.append("/*")
                    index += 2
                    while (index < source.length && !(source[index] == '*' && source.getOrNull(index + 1) == '/')) {
                        current.append(source[index])
                        index++
                    }
                    if (index >= source.length) return null
                    current.append("*/")
                    index++
                }
                char == ';' -> {
                    statements += current.toString()
                    current.setLength(0)
                }
                else -> current.append(char)
            }
            index++
        }
        if (quote != null) return null
        statements += current.toString()
        return statements.map(String::trim).filter(String::isNotEmpty)
    }

    private fun containsKeyword(statement: String): Boolean =
        Regex("""\b\w+\b""").containsMatchIn(statement) &&
            sqlKeywords.any { Regex("""\b$it\b""", RegexOption.IGNORE_CASE).containsMatchIn(statement) }

    private fun formatStatement(statement: String): String {
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        val tokens = tokenizeSql(statement)
        var index = 0
        while (index < tokens.size) {
            val token = tokens[index]
            val lower = token.lowercase(Locale.ROOT)
            val isClauseStart = lower in clauseStarters &&
                (lower != "left" && lower != "right" && lower != "inner" && lower != "outer" ||
                    tokens.getOrNull(index + 1)?.equals("join", ignoreCase = true) == true ||
                    current.isBlank())
            if (isClauseStart && current.isNotBlank()) {
                lines += current.toString().trimEnd()
                current.clear()
            }
            current.append(token)
            if (needsSpaceAfter(token, tokens.getOrNull(index + 1))) current.append(' ')
            index++
        }
        if (current.isNotBlank()) lines += current.toString().trimEnd()
        return lines.joinToString("\n")
    }

    private fun tokenizeSql(statement: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        fun flush() {
            if (current.isNotEmpty()) {
                tokens += current.toString()
                current.setLength(0)
            }
        }
        while (index < statement.length) {
            val char = statement[index]
            when {
                char == '\'' || char == '"' || char == '`' -> {
                    flush()
                    val literal = StringBuilder().append(char)
                    index++
                    while (index < statement.length) {
                        literal.append(statement[index])
                        if (statement[index] == char) {
                            if (statement.getOrNull(index + 1) == char) {
                                literal.append(statement[index + 1])
                                index++
                            } else break
                        }
                        index++
                    }
                    tokens += literal.toString()
                }
                char == '-' && statement.getOrNull(index + 1) == '-' -> {
                    flush()
                    val comment = StringBuilder()
                    while (index < statement.length && statement[index] != '\n') {
                        comment.append(statement[index])
                        index++
                    }
                    tokens += comment.toString()
                    continue
                }
                char == '/' && statement.getOrNull(index + 1) == '*' -> {
                    flush()
                    val comment = StringBuilder("/*")
                    index += 2
                    while (index < statement.length && !(statement[index] == '*' && statement.getOrNull(index + 1) == '/')) {
                        comment.append(statement[index])
                        index++
                    }
                    if (index < statement.length) comment.append("*/")
                    tokens += comment.toString()
                }
                char.isWhitespace() -> flush()
                char in "(),=;*" -> {
                    flush()
                    tokens += char.toString()
                }
                else -> current.append(char)
            }
            index++
        }
        flush()
        return tokens
    }

    private fun needsSpaceAfter(token: String, next: String?): Boolean {
        if (next == null) return false
        if (token == "." || next == ".") return false
        if (next == "," || next == ";" || next == ")" || next == "(") return false
        if (token == "(") return false
        if (token == "," || token == "=" || token == "*") return true
        if (token == ")") return true
        if (token.length == 1 && !token[0].isLetterOrDigit()) return false
        return true
    }

    private fun formatLog(source: String): String? {
        val lines = source.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        if (lines.isEmpty()) return null
        val parsed = lines.map(::parseLogLine)
        if (parsed.none { it.timestamp != null }) return null
        val timestampWidth = parsed.mapNotNull { it.timestamp }.maxOfOrNull { it.length } ?: 0
        val levelWidth = parsed.maxOf { it.level.length }
        return parsed.joinToString("\n") { entry ->
            val timestamp = (entry.timestamp ?: "-").padEnd(timestampWidth)
            "$timestamp  ${entry.level.padEnd(levelWidth)}  ${entry.message}"
        }
    }

    private data class LogEntry(val timestamp: String?, val level: String, val message: String)

    private fun parseLogLine(line: String): LogEntry {
        val logcat = logcatPattern.matchEntire(line)
        if (logcat != null) {
            return LogEntry(
                timestamp = logcat.groupValues[1],
                level = levelName(logcat.groupValues[2]),
                message = logcat.groupValues[4],
            )
        }
        val iso = isoTimestampPattern.find(line)
        val timestamp = iso?.groupValues?.get(1)
        val remainder = if (iso != null) line.substring(iso.range.last + 1).trim() else line
        val level = levelPattern.find(remainder)?.groupValues?.get(1)
        return LogEntry(
            timestamp = timestamp,
            level = levelName(level ?: "INFO"),
            message = if (level != null) remainder.replace(level, "").trim().trim(':') else remainder,
        )
    }

    private fun levelName(raw: String): String = when (raw.uppercase(Locale.ROOT)) {
        "INFORMATION" -> "INFO"
        "WARNING" -> "WARN"
        "V" -> "VERBOSE"
        "D" -> "DEBUG"
        "I" -> "INFO"
        "W" -> "WARN"
        "E" -> "ERROR"
        "F" -> "FATAL"
        else -> raw.uppercase(Locale.ROOT).take(5)
    }

    private fun summarizeStackTrace(source: String): String? {
        val lines = source.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        val javaFrames = lines.filter { it.startsWith("at ") }
        val pythonFrames = lines.filter { Regex("""^File ".*", line \d+""").containsMatchIn(it) }
        val exceptionLine = lines.firstOrNull {
            Regex("""^(?:Caused by:\s*)?[\w.$]+(?:Exception|Error|Throwable)(?::.*)?$""").containsMatchIn(it)
        } ?: lines.firstOrNull { it.contains("Exception") || it.contains("Error") }
        val causedBy = lines.filter { it.startsWith("Caused by:") }
        if (javaFrames.isEmpty() && pythonFrames.isEmpty() && exceptionLine == null) return null
        val frameCount = javaFrames.size + pythonFrames.size
        val appFrames = javaFrames.count { it.contains("dev.patrickgold.florisboard") }
        val header = exceptionLine ?: "(exception line not detected)"
        val builder = StringBuilder()
        builder.append("Exception: ").append(header).append('\n')
        if (causedBy.isNotEmpty()) {
            builder.append("Caused by: ").append(causedBy.size).append(" chained cause(s)\n")
        }
        builder.append("Frames: ").append(frameCount)
        if (javaFrames.isNotEmpty()) {
            builder.append(" (").append(appFrames).append(" in this app, ")
                .append(javaFrames.size - appFrames).append(" elsewhere)")
        }
        builder.append('\n')
        val shown = (javaFrames + pythonFrames).take(8)
        if (shown.isNotEmpty()) {
            builder.append("Top frames:\n")
            shown.forEach { builder.append("  ").append(it).append('\n') }
            if (frameCount > shown.size) builder.append("  ... ").append(frameCount - shown.size).append(" more\n")
        }
        builder.append("Static frame summary only; causes are not deobfuscated and minified frames are not resolved.")
        return builder.toString().trimEnd()
    }

    private fun scanShell(source: String): String? {
        if (source.isBlank()) return null
        val findings = shellDangerPatterns.mapNotNull { (label, pattern) ->
            pattern.find(source)?.let { "$label: ${it.value.trim()}" }
        }
        val builder = StringBuilder()
        builder.append("Shell safety scan (static pattern list, nothing executed)\n")
        if (findings.isEmpty()) {
            builder.append("No listed dangerous patterns matched.\n")
        } else {
            builder.append("Findings: ").append(findings.size).append('\n')
            findings.forEach { builder.append("  - ").append(it).append('\n') }
        }
        builder.append("Pattern list only; a clean result does not prove the command is safe, ")
            .append("and unlisted dangerous commands are not detected.")
        return builder.toString()
    }

    private fun scanSqlInjection(source: String): String? {
        if (source.isBlank()) return null
        val findings = sqlInjectionPatterns.mapNotNull { (label, pattern) ->
            pattern.find(source)?.let { "$label: ${it.value.trim().take(60)}" }
        }
        val builder = StringBuilder()
        builder.append("SQL injection scan (static pattern list, no query executed)\n")
        if (findings.isEmpty()) {
            builder.append("No listed injection patterns matched.\n")
        } else {
            builder.append("Findings: ").append(findings.size).append('\n')
            findings.forEach { builder.append("  - ").append(it).append('\n') }
        }
        builder.append("Heuristic pattern list only; a clean result is not a security guarantee.")
        return builder.toString()
    }
}
