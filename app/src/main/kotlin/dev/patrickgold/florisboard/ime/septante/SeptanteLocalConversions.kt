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
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale

object SeptanteLocalConversions {
    private data class Unit(val factorToBase: BigDecimal)

    private val number = """[+-]?(?:\d+(?:\.\d*)?|\.\d+)"""
    private val lengthUnits = units(
        "m" to "1", "meter" to "1", "meters" to "1",
        "km" to "1000", "kilometer" to "1000", "kilometers" to "1000",
        "cm" to "0.01", "centimeter" to "0.01", "centimeters" to "0.01",
        "mm" to "0.001", "millimeter" to "0.001", "millimeters" to "0.001",
        "mi" to "1609.344", "mile" to "1609.344", "miles" to "1609.344",
        "yd" to "0.9144", "yard" to "0.9144", "yards" to "0.9144",
        "ft" to "0.3048", "foot" to "0.3048", "feet" to "0.3048",
        "in" to "0.0254", "inch" to "0.0254", "inches" to "0.0254",
    )
    private val weightUnits = units(
        "kg" to "1", "kilogram" to "1", "kilograms" to "1",
        "g" to "0.001", "gram" to "0.001", "grams" to "0.001",
        "mg" to "0.000001", "milligram" to "0.000001", "milligrams" to "0.000001",
        "lb" to "0.45359237", "lbs" to "0.45359237", "pound" to "0.45359237", "pounds" to "0.45359237",
        "oz" to "0.028349523125", "ounce" to "0.028349523125", "ounces" to "0.028349523125",
    )
    private val volumeUnits = units(
        "l" to "1", "liter" to "1", "liters" to "1", "litre" to "1", "litres" to "1",
        "ml" to "0.001", "milliliter" to "0.001", "milliliters" to "0.001",
        "gal" to "3.785411784", "gallon" to "3.785411784", "gallons" to "3.785411784",
        "qt" to "0.946352946", "quart" to "0.946352946", "quarts" to "0.946352946",
        "pt" to "0.473176473", "pint" to "0.473176473", "pints" to "0.473176473",
        "cup" to "0.2365882365", "cups" to "0.2365882365",
        "floz" to "0.0295735295625", "fl_oz" to "0.0295735295625",
    )

    fun execute(actionId: String, source: String): String? = when (actionId) {
        "unit-length" -> convertUnit(source, lengthUnits)
        "unit-weight" -> convertUnit(source, weightUnits)
        "unit-volume" -> convertUnit(source, volumeUnits)
        "unit-temperature" -> convertTemperature(source)
        "unit-base" -> convertBase(source)
        "unit-hex-decimal" -> convertHexDecimal(source)
        "finance-tax" -> calculateFinance(source, "tax")
        "finance-tip" -> calculateFinance(source, "tip")
        "finance-loan" -> calculateLoan(source)
        "text-reading-time" -> estimateReadingTime(source)
        else -> null
    }

    private fun units(vararg definitions: Pair<String, String>): Map<String, Unit> =
        definitions.associate { (name, factor) -> name to Unit(factor.toBigDecimal()) }

    private fun convertUnit(source: String, units: Map<String, Unit>): String? {
        val match = Regex("""^\s*($number)\s+([a-z_]+)\s+(?:to|in)\s+([a-z_]+)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val fromName = match.groupValues[2].lowercase(Locale.ROOT)
        val toName = match.groupValues[3].lowercase(Locale.ROOT)
        val from = units[fromName] ?: return null
        val to = units[toName] ?: return null
        val input = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val converted = input.multiply(from.factorToBase)
            .divide(to.factorToBase, 12, RoundingMode.HALF_UP)
        return "${format(input)} $fromName = ${format(converted)} $toName"
    }

    private fun convertTemperature(source: String): String? {
        val match = Regex("""^\s*($number)\s*(°?[cfk])\s+(?:to|in)\s+(°?[cfk])\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val input = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val from = match.groupValues[2].replace("°", "").uppercase(Locale.ROOT)
        val to = match.groupValues[3].replace("°", "").uppercase(Locale.ROOT)
        val value = input.toDouble()
        val celsius = when (from) {
            "C" -> value
            "F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> return null
        }
        if (celsius < -273.15) return null
        val converted = when (to) {
            "C" -> celsius
            "F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> return null
        }
        if (!converted.isFinite()) return null
        return "${format(input)}°$from = ${format(BigDecimal.valueOf(converted))}°$to"
    }

    private fun convertBase(source: String): String? {
        val match = Regex("""^\s*([+-]?[0-9a-z]+)\s+base\s+(\d{1,2})\s+to\s+base\s+(\d{1,2})\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val fromRadix = match.groupValues[2].toIntOrNull()?.takeIf { it in 2..36 } ?: return null
        val toRadix = match.groupValues[3].toIntOrNull()?.takeIf { it in 2..36 } ?: return null
        val value = try {
            BigInteger(match.groupValues[1], fromRadix)
        } catch (_: NumberFormatException) {
            return null
        }
        return "${match.groupValues[1]} (base $fromRadix) = ${value.toString(toRadix).uppercase(Locale.ROOT)} (base $toRadix)"
    }

    private fun convertHexDecimal(source: String): String? {
        val match = Regex("""^\s*(0x[0-9a-f]+|-?[0-9]+)\s+(?:to\s+)?(hex|decimal|dec)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val rawValue = match.groupValues[1]
        val target = match.groupValues[2].lowercase(Locale.ROOT)
        val isHexInput = rawValue.startsWith("0x", ignoreCase = true)
        val value = try {
            BigInteger(if (isHexInput) rawValue.drop(2) else rawValue, if (isHexInput) 16 else 10)
        } catch (_: NumberFormatException) {
            return null
        }
        return when (target) {
            "hex" -> "0x${value.toString(16).uppercase(Locale.ROOT)}"
            "decimal", "dec" -> value.toString(10)
            else -> null
        }
    }

    private fun calculateFinance(source: String, kind: String): String? {
        val match = Regex("""^\s*($number)\s*%\s+(?:on|of)\s+($number)(?:\s+for\s+([1-9]\d*))?\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(source) ?: return null
        val rate = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val principal = match.groupValues[2].toBigDecimalOrNull() ?: return null
        if (rate.signum() < 0 || principal.signum() < 0) return null
        val extra = rate.multiply(principal).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
        val total = principal.add(extra).setScale(2, RoundingMode.HALF_UP)
        val label = if (kind == "tax") "Tax" else "Tip"
        val result = "$label: ${format(extra)}\nTotal: ${format(total)}"
        val partySize = match.groupValues[3].toIntOrNull()
        if (kind == "tip" && partySize != null) {
            val perPerson = total.divide(BigDecimal.valueOf(partySize.toLong()), 2, RoundingMode.HALF_UP)
            return "$result\nPer person ($partySize): ${format(perPerson)}"
        }
        return result
    }

    private fun calculateLoan(source: String): String? {
        val match = Regex(
            """^\s*($number)\s+at\s+($number)\s*%\s+for\s+([1-9]\d*)\s*(?:months?|mos?|m)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(source) ?: return null
        val principal = match.groupValues[1].toBigDecimalOrNull() ?: return null
        val annualRate = match.groupValues[2].toBigDecimalOrNull() ?: return null
        val months = match.groupValues[3].toIntOrNull() ?: return null
        if (principal.signum() <= 0 || annualRate.signum() < 0 || months <= 0 || months > 1200) return null
        val monthlyRate = annualRate.divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP)
        val payment = if (monthlyRate.signum() == 0) {
            principal.divide(BigDecimal.valueOf(months.toLong()), 2, RoundingMode.HALF_UP)
        } else {
            val growth = BigDecimal.ONE.add(monthlyRate).pow(months)
            monthlyRate.multiply(growth).divide(growth.subtract(BigDecimal.ONE), 10, RoundingMode.HALF_UP)
                .multiply(principal).setScale(2, RoundingMode.HALF_UP)
        }
        val totalPaid = payment.multiply(BigDecimal.valueOf(months.toLong())).setScale(2, RoundingMode.HALF_UP)
        val totalInterest = totalPaid.subtract(principal).setScale(2, RoundingMode.HALF_UP)
        return "Monthly payment: ${format(payment)}\n" +
            "Total interest: ${format(totalInterest)}\n" +
            "Total paid: ${format(totalPaid)}\n" +
            "Fixed-rate equal monthly payments over $months months; excludes taxes, fees and insurance."
    }

    private fun estimateReadingTime(source: String): String {
        val words = Regex("""[\p{L}\p{N}][\p{L}\p{N}\p{M}]*(?:['’][\p{L}\p{N}][\p{L}\p{N}\p{M}]*)*""")
            .findAll(source)
            .count()
        val minutes = (words + 199) / 200
        return "$words words\nEstimated reading time: $minutes min at 200 words/min"
    }

    private fun format(value: BigDecimal): String {
        val normalized = value.stripTrailingZeros()
        return if (normalized.scale() < 0) normalized.setScale(0).toPlainString() else normalized.toPlainString()
    }
}
