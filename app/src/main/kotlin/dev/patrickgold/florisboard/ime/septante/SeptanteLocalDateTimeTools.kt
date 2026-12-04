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

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale

object SeptanteLocalDateTimeTools {
    fun execute(actionId: String, source: String): String? = when (actionId) {
        "text-date-difference" -> dateDifference(source)
        "text-date-add" -> dateAdd(source)
        "text-time-zone" -> timeZoneConversion(source)
        "text-timestamp" -> timestampConversion(source)
        else -> null
    }

    private fun dateDifference(source: String): String? {
        val match = Regex("""^\s*(\d{4}-\d{2}-\d{2})\s+to\s+(\d{4}-\d{2}-\d{2})\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        return try {
            val start = LocalDate.parse(match.groupValues[1])
            val end = LocalDate.parse(match.groupValues[2])
            "Difference: ${ChronoUnit.DAYS.between(start, end)} days"
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun dateAdd(source: String): String? {
        val match = Regex("""^\s*(\d{4}-\d{2}-\d{2})\s+([+-]?)\s*(\d+)\s+(day|days|week|weeks|month|months|year|years)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        return try {
            val date = LocalDate.parse(match.groupValues[1])
            val magnitude = match.groupValues[3].toLongOrNull() ?: return null
            if (match.groupValues[2] == "-" && magnitude == Long.MIN_VALUE) return null
            val amount = if (match.groupValues[2] == "-") -magnitude else magnitude
            val result = when (match.groupValues[4].lowercase(Locale.ROOT)) {
                "day", "days" -> date.plusDays(amount)
                "week", "weeks" -> date.plusWeeks(amount)
                "month", "months" -> date.plusMonths(amount)
                "year", "years" -> date.plusYears(amount)
                else -> return null
            }
            result.toString()
        } catch (_: DateTimeException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    private fun timeZoneConversion(source: String): String? {
        val match = Regex(
            """^\s*(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2})\s+([^\s]+)\s+to\s+([^\s]+)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(source) ?: return null
        return try {
            val localDateTime = LocalDateTime.parse("${match.groupValues[1]}T${match.groupValues[2]}")
            val sourceZone = ZoneId.of(match.groupValues[3])
            val targetZone = ZoneId.of(match.groupValues[4])
            val validOffsets = sourceZone.rules.getValidOffsets(localDateTime)
            if (validOffsets.size != 1) return null
            val converted = localDateTime.atZone(sourceZone).withZoneSameInstant(targetZone)
            DateTimeFormatter.ISO_ZONED_DATE_TIME.format(converted)
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun timestampConversion(source: String): String? {
        val unixMatch = Regex("""^\s*unix\s+([+-]?\d+)\s+(s|ms|seconds|milliseconds)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source)
        if (unixMatch != null) {
            val value = unixMatch.groupValues[1].toLongOrNull() ?: return null
            return try {
                val instant = when (unixMatch.groupValues[2].lowercase(Locale.ROOT)) {
                    "s", "seconds" -> Instant.ofEpochSecond(value)
                    "ms", "milliseconds" -> Instant.ofEpochMilli(value)
                    else -> return null
                }
                "UTC: ${DateTimeFormatter.ISO_INSTANT.format(instant)}"
            } catch (_: DateTimeException) {
                null
            }
        }
        return try {
            val instant = Instant.parse(source.trim())
            "Unix seconds: ${instant.epochSecond}\nUnix milliseconds: ${instant.toEpochMilli()}"
        } catch (_: DateTimeParseException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }
}
