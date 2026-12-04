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

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Collator
import java.text.NumberFormat
import java.time.DateTimeException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.IllformedLocaleException
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object SeptanteLocalPreviewTools {
    private const val RLI = "\u2067"
    private const val PDI = "\u2069"
    private const val MAX_DIFF_LINES = 120
    private const val MAX_REGEX_PATTERN = 128
    private const val MAX_REGEX_SUBJECT = 4096
    private const val MAX_REGEX_MATCHES = 20
    private const val MAX_CRON_RESULTS = 5
    private val json = Json { prettyPrint = true }
    private val secretKeys = setOf(
        "password", "passwd", "secret", "token", "apikey", "authorization",
        "accesstoken", "refreshtoken", "privatekey", "clientsecret",
    )
    private val sensitiveHeaders = setOf(
        "authorization", "proxy-authorization", "cookie", "set-cookie",
        "x-api-key", "x-auth-token", "x-access-token",
    )
    private val nestedQuantifier = Regex("""\((?:[^()\\]|\\.)*[+*](?:[^()\\]|\\.)*\)[+*{]""")
    private val alternationQuantifier = Regex("""\([^()]*\|[^()]*\)[*+{]""")
    private val secretPatterns = listOf(
        Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z ]*PRIVATE KEY-----"""),
        Regex("""\bAKIA[0-9A-Z]{16}\b"""),
        Regex("""\bgh[pousr]_[A-Za-z0-9]{20,}\b"""),
        Regex("""(?i)\bBearer\s+[A-Za-z0-9\-._~+/]+=*"""),
        Regex("""(?i)\b(api[_-]?key|secret|token|password|passwd)\b(\s*[:=]\s*)(?:"[^"]*"|'[^']*'|\S+)"""),
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-rtl-isolate" -> isolateRtl(source)
        "text-locale-case" -> localeCase(source)
        "text-locale-number" -> localeNumber(source)
        "text-locale-date" -> localeDate(source)
        "text-locale-sort" -> localeSort(source)
        "text-duration" -> duration(source)
        "text-diff" -> lineDiff(source)
        "text-redact-secrets" -> redactSecrets(source)
        "text-redact-json" -> redactJson(source)
        "text-redact-headers" -> redactHeaders(source)
        "text-regex-test" -> regexTest(source)
        "text-cron" -> cronPreview(source)
        "unit-dpi" -> dpi(source)
        else -> null
    }

    fun usage(actionId: String): String? = when (actionId) {
        "text-locale-case" -> "Usage: <locale> upper|lower|title: <text>, e.g. tr-TR upper: istanbul"
        "text-locale-number" -> "Usage: <locale> <number> with a dot decimal point, e.g. de-DE 1234.5"
        "text-locale-date" -> "Usage: <locale> <YYYY-MM-DD>, e.g. fr-FR 2026-12-04"
        "text-locale-sort" -> "Usage: first line is the locale tag, following lines are sorted, e.g. de-DE, then one item per line"
        "text-duration" -> "Usage: <duration> +/- <duration> using H:MM:SS, HhMm or Hm s units, e.g. 1:30 + 0:45 or 2h - 30m"
        "text-diff" -> "Usage: before lines, then a line containing only ---, then after lines"
        "text-regex-test" -> "Usage: first line is /pattern/ims, following lines are the subject text (max $MAX_REGEX_SUBJECT characters)"
        "text-cron" -> "Usage: <minute> <hour> <day-of-month> <month> <day-of-week> from YYYY-MM-DDTHH:MM, e.g. 0 9 * * 1 from 2026-12-07T08:00"
        "unit-dpi" -> "Usage: <px> px <dpi> dpi to <dpi> dpi, or <length> in|mm at <ppi> ppi"
        else -> null
    }

    private fun isolateRtl(source: String): String {
        if (source.isEmpty()) return "No characters"
        return "RTL isolate markers U+2067 and U+2069. This does not reshape, translate, or validate text.\n$RLI$source$PDI"
    }

    private fun localeCase(source: String): String? {
        val match = Regex("""^\s*([A-Za-z0-9]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)\s+(upper|lower|title)\s*:\s*([\s\S]+)$""")
            .matchEntire(source) ?: return null
        val locale = localeOrNull(match.groupValues[1]) ?: return null
        val text = match.groupValues[3]
        if (text.isBlank()) return null
        return when (match.groupValues[2]) {
            "upper" -> text.uppercase(locale)
            "lower" -> text.lowercase(locale)
            else -> titleCase(text, locale)
        }
    }

    private fun localeNumber(source: String): String? {
        val match = Regex("""^\s*([A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)\s+([+-]?(?:\d+(?:\.\d*)?|\.\d+))\s*$""")
            .matchEntire(source) ?: return null
        val locale = localeOrNull(match.groupValues[1]) ?: return null
        val number = match.groupValues[2].toBigDecimalOrNull() ?: return null
        val fractionDigits = number.scale().coerceIn(0, 8)
        val format = NumberFormat.getNumberInstance(locale)
        format.roundingMode = RoundingMode.HALF_UP
        format.minimumFractionDigits = fractionDigits
        format.maximumFractionDigits = fractionDigits
        format.isGroupingUsed = true
        return "Locale number (${locale.toLanguageTag()}): ${format.format(number)}\n" +
            "The input decimal point is a dot. This does not parse locale-formatted numbers or currency."
    }

    private fun localeDate(source: String): String? {
        val match = Regex("""^\s*([A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)\s+(\d{4}-\d{2}-\d{2})\s*$""")
            .matchEntire(source) ?: return null
        val locale = localeOrNull(match.groupValues[1]) ?: return null
        val date = try {
            LocalDate.parse(match.groupValues[2])
        } catch (_: DateTimeParseException) {
            return null
        }
        val formatted = DateTimeFormatter.ofPattern("d MMMM uuuu", locale).format(date)
        return "Locale date (${locale.toLanguageTag()}): $formatted\nInput must be an ISO date."
    }

    private fun localeSort(source: String): String? {
        val lines = source.split(Regex("""\r?\n"""))
        if (lines.size < 2) return null
        val locale = localeOrNull(lines.first().trim()) ?: return null
        val collator = Collator.getInstance(locale)
        collator.strength = Collator.TERTIARY
        collator.decomposition = Collator.CANONICAL_DECOMPOSITION
        val sorted = lines.drop(1).withIndex().sortedWith { left, right ->
            val compared = collator.compare(left.value, right.value)
            if (compared != 0) compared else left.index - right.index
        }
        return "Locale sort (${locale.toLanguageTag()}):\n${sorted.joinToString("\n") { it.value }}\n" +
            "Collation uses the platform locale data and does not apply a custom dictionary."
    }

    private fun duration(source: String): String? {
        val match = Regex("""^\s*(\S+)\s*([+-])\s*(\S+)\s*$""").matchEntire(source) ?: return null
        val left = parseDuration(match.groupValues[1]) ?: return null
        val right = parseDuration(match.groupValues[2].let { sign ->
            if (sign == "-") "-${match.groupValues[3]}" else match.groupValues[3]
        }) ?: return null
        return try {
            formatDuration(left.plus(right))
        } catch (_: ArithmeticException) {
            null
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun lineDiff(source: String): String? {
        val marker = Regex("""\r?\n---\r?\n""").find(source) ?: return null
        val before = source.substring(0, marker.range.first).split(Regex("""\r?\n"""))
        val after = source.substring(marker.range.last + 1).split(Regex("""\r?\n"""))
        if (before.size > MAX_DIFF_LINES || after.size > MAX_DIFF_LINES) return null
        val lengths = Array(before.size + 1) { IntArray(after.size + 1) }
        for (i in before.indices) {
            for (j in after.indices) {
                lengths[i + 1][j + 1] = if (before[i] == after[j]) {
                    lengths[i][j] + 1
                } else {
                    maxOf(lengths[i][j + 1], lengths[i + 1][j])
                }
            }
        }
        val lines = mutableListOf<String>()
        fun walk(i: Int, j: Int) {
            when {
                i > 0 && j > 0 && before[i - 1] == after[j - 1] -> {
                    walk(i - 1, j - 1)
                    lines += "  ${before[i - 1]}"
                }
                j > 0 && (i == 0 || lengths[i][j - 1] >= lengths[i - 1][j]) -> {
                    walk(i, j - 1)
                    lines += "+ ${after[j - 1]}"
                }
                i > 0 -> {
                    walk(i - 1, j)
                    lines += "- ${before[i - 1]}"
                }
            }
        }
        walk(before.size, after.size)
        return "Line diff preview. This is not a word, formatting, or document diff.\n${lines.joinToString("\n")}"
    }

    private fun redactSecrets(source: String): String {
        var count = 0
        var text = source
        for (pattern in secretPatterns) {
            text = pattern.replace(text) { match ->
                count++
                if (match.groupValues.size > 2 && match.groupValues[2].isNotEmpty()) {
                    "${match.groupValues[1]}${match.groupValues[2]}[REDACTED]"
                } else {
                    "[REDACTED]"
                }
            }
        }
        return "Redacted secret-like patterns: $count\n$text\n" +
            "Pattern list only. Unlisted secrets can remain visible."
    }

    private fun redactJson(source: String): String? {
        val element = try {
            json.parseToJsonElement(source)
        } catch (_: IllegalArgumentException) {
            return null
        }
        var count = 0
        fun walk(value: JsonElement): JsonElement = when (value) {
            is JsonObject -> JsonObject(value.mapValues { (key, child) ->
                if (key.lowercase(Locale.ROOT).replace("_", "").replace("-", "") in secretKeys) {
                    count++
                    JsonPrimitive("[REDACTED]")
                } else {
                    walk(child)
                }
            })
            is JsonArray -> JsonArray(value.map(::walk))
            else -> value
        }
        val redacted = walk(element)
        return "Redacted JSON fields: $count\n${json.encodeToString(JsonElement.serializer(), redacted)}\n" +
            "Only listed field names are redacted. Other secret values stay unchanged."
    }

    private fun redactHeaders(source: String): String {
        var count = 0
        val lines = source.split(Regex("""\r?\n""")).map { line ->
            val match = Regex("""^(\s*)([A-Za-z0-9-]+)(\s*:\s*)(.*)$""").matchEntire(line) ?: return@map line
            if (match.groupValues[2].lowercase(Locale.ROOT) !in sensitiveHeaders) return@map line
            count++
            "${match.groupValues[1]}${match.groupValues[2]}${match.groupValues[3]}[REDACTED]"
        }
        return "Redacted HTTP headers: $count\n${lines.joinToString("\n")}\n" +
            "Listed header names only. This does not inspect HTTP bodies."
    }

    private fun regexTest(source: String): String? {
        val splitAt = source.indexOf('\n')
        if (splitAt <= 0) return null
        val patternLine = source.substring(0, splitAt).trim()
        val subject = source.substring(splitAt + 1).removePrefix("\r")
        val delimited = Regex("""^/(.*)/([ims]{0,3})$""").matchEntire(patternLine) ?: return null
        val pattern = delimited.groupValues[1]
        if (pattern.isEmpty() || pattern.length > MAX_REGEX_PATTERN || nestedQuantifier.containsMatchIn(pattern)) {
            return null
        }
        if (subject.length > MAX_REGEX_SUBJECT) return null
        val flagChars = delimited.groupValues[2]
        val options = mutableSetOf<RegexOption>()
        if ('i' in flagChars) options += RegexOption.IGNORE_CASE
        if ('m' in flagChars) options += RegexOption.MULTILINE
        if ('s' in flagChars) options += RegexOption.DOT_MATCHES_ALL
        if (alternationQuantifier.containsMatchIn(pattern)) return null
        val regex = try {
            Regex(pattern, options)
        } catch (_: IllegalArgumentException) {
            return null
        }
        val matches = regex.findAll(subject).take(MAX_REGEX_MATCHES + 1).toList()
        val shown = matches.take(MAX_REGEX_MATCHES)
        val extra = if (matches.size > MAX_REGEX_MATCHES) "\nShowing first $MAX_REGEX_MATCHES matches" else ""
        val body = if (shown.isEmpty()) {
            "No matches"
        } else {
            shown.mapIndexed { index, match -> "${index + 1}: ${match.value} [${match.range.first},${match.range.last + 1}]" }
                .joinToString("\n")
        }
        return "Matches: ${shown.size}$extra\n$body\n" +
            "Java regex preview. Nested or alternation quantifier patterns are rejected, " +
            "and subjects are limited to $MAX_REGEX_SUBJECT characters."
    }

    private fun cronPreview(source: String): String? {
        val match = Regex("""^\s*(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s+from\s+(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})\s*$""")
            .matchEntire(source) ?: return null
        val minute = parseCronField(match.groupValues[1], 0, 59) ?: return null
        val hour = parseCronField(match.groupValues[2], 0, 23) ?: return null
        val dayOfMonth = parseCronField(match.groupValues[3], 1, 31) ?: return null
        val month = parseCronField(match.groupValues[4], 1, 12) ?: return null
        val dayOfWeek = parseCronField(match.groupValues[5], 0, 7)
            ?.map { if (it == 7) 0 else it }
            ?.toSet()
            ?: return null
        val start = try {
            LocalDateTime.parse(match.groupValues[6])
        } catch (_: DateTimeParseException) {
            return null
        }
        val dayOfMonthRestricted = match.groupValues[3] != "*"
        val dayOfWeekRestricted = match.groupValues[5] != "*"
        val results = mutableListOf<LocalDateTime>()
        var day = start.toLocalDate()
        val lastDay = day.plusDays(366)
        while (!day.isAfter(lastDay) && results.size < MAX_CRON_RESULTS) {
            if (day.monthValue in month && cronDayMatches(day, dayOfMonth, dayOfWeek, dayOfMonthRestricted, dayOfWeekRestricted)) {
                for (hourValue in hour.sorted()) {
                    for (minuteValue in minute.sorted()) {
                        val candidate = day.atTime(hourValue, minuteValue)
                        if (candidate.isAfter(start)) results += candidate
                        if (results.size == MAX_CRON_RESULTS) break
                    }
                    if (results.size == MAX_CRON_RESULTS) break
                }
            }
            day = day.plusDays(1)
        }
        val listed = if (results.isEmpty()) "No match within 366 days" else results.joinToString("\n")
        return "Next local times after ${match.groupValues[6]}:\n$listed\n" +
            "Five-field minute schedule only. Names, seconds, time zones, and @aliases are not supported. " +
            "When both day fields are restricted, either field can match."
    }

    private fun dpi(source: String): String? {
        val pixels = Regex(
            """^\s*([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*px\s+([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*(?:dpi|ppi)\s+to\s+([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*(?:dpi|ppi)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(source)
        if (pixels != null) {
            val value = pixels.groupValues[1].toBigDecimalOrNull() ?: return null
            val from = pixels.groupValues[2].toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null
            val to = pixels.groupValues[3].toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null
            val converted = value.multiply(to).divide(from, 4, RoundingMode.HALF_UP).stripTrailingZeros()
            return "${plain(value)} px at ${plain(from)} dpi = ${converted.toPlainString()} px at ${plain(to)} dpi"
        }
        val physical = Regex(
            """^\s*([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*(in|mm)\s+at\s+([+]?(?:\d+(?:\.\d*)?|\.\d+))\s*(?:dpi|ppi)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(source) ?: return null
        val length = physical.groupValues[1].toBigDecimalOrNull() ?: return null
        val density = physical.groupValues[3].toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null
        val inches = if (physical.groupValues[2].equals("mm", ignoreCase = true)) {
            length.divide(BigDecimal("25.4"), 8, RoundingMode.HALF_UP)
        } else {
            length
        }
        val converted = inches.multiply(density).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros()
        return "${plain(length)} ${physical.groupValues[2].lowercase(Locale.ROOT)} at ${plain(density)} ppi = ${converted.toPlainString()} px"
    }

    private fun titleCase(text: String, locale: Locale): String {
        val result = StringBuilder()
        var capitalizeNext = true
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val character = String(intArrayOf(codePoint), 0, 1)
            if (Character.isLetter(codePoint)) {
                result.append(if (capitalizeNext) character.uppercase(locale) else character.lowercase(locale))
                capitalizeNext = false
            } else {
                result.append(character)
                capitalizeNext = !Character.isLetterOrDigit(codePoint)
            }
            index += Character.charCount(codePoint)
        }
        return result.toString()
    }

    private fun localeOrNull(tag: String): Locale? = try {
        val locale = Locale.Builder().setLanguageTag(tag.replace('_', '-')).build()
        if (locale.language.isEmpty()) null else locale
    } catch (_: IllformedLocaleException) {
        null
    }

    private fun parseDuration(token: String): Duration? {
        val negative = token.startsWith("-")
        val body = token.removePrefix("-")
        if (body.isEmpty() || body.startsWith("-")) return null
        val clock = Regex("""^(\d+):(\d{1,2})(?::(\d{1,2}))?$""").matchEntire(body)
        val seconds = if (clock != null) {
            val hours = clock.groupValues[1].toLongOrNull() ?: return null
            val minutes = clock.groupValues[2].toLongOrNull() ?: return null
            val secs = clock.groupValues[3].toLongOrNull() ?: 0L
            if (hours > 100_000 || minutes !in 0..59 || secs !in 0..59) return null
            hours * 3600 + minutes * 60 + secs
        } else {
            val compact = Regex("""^(?:(\d+)h)?(?:(\d+)m)?(?:(\d+)s)?$""", RegexOption.IGNORE_CASE)
                .matchEntire(body) ?: return null
            if (compact.groupValues.drop(1).all(String::isEmpty)) return null
            val hours = compact.groupValues[1].toLongOrNull() ?: 0L
            val minutes = compact.groupValues[2].toLongOrNull() ?: 0L
            val secs = compact.groupValues[3].toLongOrNull() ?: 0L
            if (hours > 100_000 || minutes > 10_000_000 || secs > 10_000_000) return null
            hours * 3600 + minutes * 60 + secs
        }
        if (seconds < 0) return null
        val duration = Duration.ofSeconds(seconds)
        return if (negative) duration.negated() else duration
    }

    private fun formatDuration(duration: Duration): String {
        val sign = if (duration.isNegative) "-" else ""
        val seconds = duration.abs().seconds
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainder = seconds % 60
        return "Duration: $sign$hours:${minutes.toString().padStart(2, '0')}:${remainder.toString().padStart(2, '0')}\n" +
            "Clock arithmetic only. It does not handle dates or time zones."
    }

    private fun parseCronField(expression: String, min: Int, max: Int): Set<Int>? {
        if (expression.length > 80) return null
        val values = mutableSetOf<Int>()
        for (part in expression.split(',')) {
            val piece = Regex("""^(\*|\d+)(?:-(\d+))?(?:/(\d+))?$""").matchEntire(part) ?: return null
            val startToken = piece.groupValues[1]
            val endToken = piece.groupValues[2]
            val step = if (piece.groupValues[3].isEmpty()) 1 else piece.groupValues[3].toIntOrNull() ?: return null
            if (startToken == "*" && endToken.isNotEmpty()) return null
            if (step !in 1..max) return null
            val start = if (startToken == "*") min else startToken.toIntOrNull() ?: return null
            val end = if (endToken.isEmpty()) {
                if (startToken == "*") max else start
            } else {
                endToken.toIntOrNull() ?: return null
            }
            if (start !in min..max || end !in min..max || start > end) return null
            var value = start
            while (value <= end) {
                values += value
                if (value > end - step) break
                value += step
            }
        }
        return values.takeIf { it.isNotEmpty() }
    }

    private fun cronDayMatches(
        day: LocalDate,
        dayOfMonth: Set<Int>,
        dayOfWeek: Set<Int>,
        dayOfMonthRestricted: Boolean,
        dayOfWeekRestricted: Boolean,
    ): Boolean {
        val cronDay = if (day.dayOfWeek.value == 7) 0 else day.dayOfWeek.value
        val monthDayMatches = day.dayOfMonth in dayOfMonth
        val weekDayMatches = cronDay in dayOfWeek
        return when {
            dayOfMonthRestricted && dayOfWeekRestricted -> monthDayMatches || weekDayMatches
            dayOfMonthRestricted -> monthDayMatches
            dayOfWeekRestricted -> weekDayMatches
            else -> true
        }
    }

    private fun plain(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()
}
