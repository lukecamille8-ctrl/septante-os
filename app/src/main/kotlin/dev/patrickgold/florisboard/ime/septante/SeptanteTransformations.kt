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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object SeptanteTransformations {
    fun transform(source: String, operation: SeptanteOperationKind): String? = when (operation) {
        SeptanteOperationKind.CALCULATE -> calculate(source)
        SeptanteOperationKind.UPPERCASE -> source.uppercase(Locale.ROOT)
        SeptanteOperationKind.LOWERCASE -> source.lowercase(Locale.ROOT)
        SeptanteOperationKind.TRIM -> source.trim()
        SeptanteOperationKind.TITLE_CASE -> titleCase(source)
        SeptanteOperationKind.SENTENCE_CASE -> sentenceCase(source)
        SeptanteOperationKind.TO_BULLETS -> source.lineSequence()
            .filter { it.isNotBlank() }
            .joinToString("\n") { "• ${it.trim()}" }
        SeptanteOperationKind.REMOVE_LINE_BREAKS -> collapseWhitespace(source)
    }

    fun calculatePercentageChange(expression: String): String? {
        val match = PERCENT_CHANGE_PATTERN.matchEntire(expression.trim()) ?: return null
        val previous = calculate(match.groupValues[1])?.toBigDecimalOrNull() ?: return null
        val current = calculate(match.groupValues[2])?.toBigDecimalOrNull() ?: return null
        if (previous.compareTo(BigDecimal.ZERO) == 0) return null
        val change = current.subtract(previous)
            .multiply(BigDecimal.valueOf(100))
            .divide(previous, 6, RoundingMode.HALF_UP)
        return formatDecimal(change)
    }

    private fun collapseWhitespace(source: String): String = buildString {
        var pendingSpace = false
        source.forEach { character ->
            if (character.isWhitespace()) {
                if (isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) append(' ')
                append(character)
                pendingSpace = false
            }
        }
    }

    private fun titleCase(source: String): String {
        val minorWords = setOf("a", "an", "and", "at", "but", "by", "for", "in", "nor", "of", "on", "or", "the", "to", "with")
        return source.lowercase(Locale.ROOT).split(Regex("\\s+")).mapIndexed { index, word ->
            val normalized = word.trim('.', ',', ':', ';')
            if (index > 0 && normalized in minorWords) word
            else word.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }.joinToString(" ")
    }

    private fun sentenceCase(source: String): String {
        val lower = source.lowercase(Locale.ROOT)
        var capitalize = true
        return buildString {
            lower.forEach { char ->
                if (capitalize && char.isLetter()) {
                    append(char.titlecase(Locale.ROOT))
                    capitalize = false
                } else {
                    append(char)
                }
                if (char == '.' || char == '!' || char == '?' || char == '\n') capitalize = true
            }
        }
    }

    internal fun calculate(expression: String): String? {
        val percentageOf = PERCENT_OF_PATTERN.matchEntire(expression.trim())
        if (percentageOf != null) {
            val percentage = calculate(percentageOf.groupValues[1])?.toBigDecimalOrNull() ?: return null
            val amount = calculate(percentageOf.groupValues[2])?.toBigDecimalOrNull() ?: return null
            return formatDecimal(
                percentage.multiply(amount).divide(BigDecimal.valueOf(100), 12, RoundingMode.HALF_UP),
            )
        }
        val sanitized = expression.filter { !it.isWhitespace() }
        if (sanitized.isEmpty()) return null
        return try {
            val parser = ExpressionParser(sanitized)
            val value = parser.parse()
            if (parser.position != sanitized.length) return null
            formatDecimal(value)
        } catch (_: ArithmeticException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun formatDecimal(value: BigDecimal): String {
        val normalized = value.stripTrailingZeros()
        return if (normalized.scale() < 0) normalized.setScale(0).toPlainString() else normalized.toPlainString()
    }

    private val PERCENT_OF_PATTERN = Regex("""(.+?)\s*%\s+of\s+(.+)""", RegexOption.IGNORE_CASE)
    private val PERCENT_CHANGE_PATTERN = Regex("""from\s+(.+?)\s+to\s+(.+)""", RegexOption.IGNORE_CASE)

    private class ExpressionParser(private val input: String) {
        var position = 0

        fun parse(): BigDecimal {
            var value = parseTerm()
            while (position < input.length) {
                val operator = input[position]
                if (operator != '+' && operator != '-') break
                position++
                val right = parseTerm()
                value = if (operator == '+') value.plus(right) else value.minus(right)
            }
            return value
        }

        private fun parseTerm(): BigDecimal {
            var value = parseUnary()
            while (position < input.length) {
                val operator = input[position]
                if (operator != '*' && operator != '/' && operator != 'x' && operator != 'X') break
                position++
                val right = parseUnary()
                value = if (operator == '/') {
                    if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException()
                    value.divide(right, 12, RoundingMode.HALF_UP).stripTrailingZeros()
                } else {
                    value.multiply(right)
                }
            }
            return value
        }

        private fun parseUnary(): BigDecimal {
            if (position >= input.length) throw ArithmeticException()
            if (input[position] == '+') {
                position++
                return parseUnary()
            }
            if (input[position] == '-') {
                position++
                return parseUnary().negate()
            }
            var value = parseFactor()
            if (position < input.length && input[position] == '^') {
                position++
                val exponent = parseUnary()
                if (exponent.stripTrailingZeros().scale() > 0 ||
                    exponent.compareTo(BigDecimal.valueOf(100)) > 0 ||
                    exponent.compareTo(BigDecimal.valueOf(-100)) < 0) {
                    throw ArithmeticException()
                }
                val powered = value.toDouble().pow(exponent.toDouble())
                if (!powered.isFinite()) throw ArithmeticException()
                value = BigDecimal.valueOf(powered).stripTrailingZeros()
            }
            return value
        }

        private fun parseFactor(): BigDecimal {
            if (position >= input.length) throw ArithmeticException()
            if (input[position] == '(') {
                position++
                val value = parse()
                if (position >= input.length || input[position] != ')') throw ArithmeticException()
                position++
                return value
            }
            if (input[position].isLetter()) {
                val start = position
                while (position < input.length && input[position].isLetter()) position++
                val name = input.substring(start, position).lowercase(Locale.ROOT)
                if (name == "pi") return BigDecimal.valueOf(Math.PI)
                if (name == "e") return BigDecimal.valueOf(Math.E)
                if (position >= input.length || input[position] != '(') throw ArithmeticException()
                position++
                val argument = parse()
                if (position >= input.length || input[position] != ')') throw ArithmeticException()
                position++
                val value = argument.toDouble()
                val result = when (name) {
                    "sqrt" -> sqrt(value)
                    "sin" -> sin(value)
                    "cos" -> cos(value)
                    "tan" -> tan(value)
                    "ln" -> ln(value)
                    "log" -> log10(value)
                    "abs" -> abs(value)
                    else -> throw ArithmeticException()
                }
                if (!result.isFinite()) throw ArithmeticException()
                return BigDecimal.valueOf(result).stripTrailingZeros()
            }
            val start = position
            while (position < input.length && (input[position].isDigit() || input[position] == '.')) {
                position++
            }
            if (start == position) throw ArithmeticException()
            return try {
                BigDecimal(input.substring(start, position))
            } catch (_: NumberFormatException) {
                throw ArithmeticException()
            }
        }
    }
}
