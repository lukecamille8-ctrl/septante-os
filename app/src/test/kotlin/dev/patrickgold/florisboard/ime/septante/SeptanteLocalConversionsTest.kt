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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeptanteLocalConversionsTest {
    @Test
    fun `length weight and volume conversions use common units`() {
        assertEquals("10 km = 6.213711922373 mi", SeptanteLocalConversions.execute("unit-length", "10 km to mi"))
        assertEquals("5 mi = 8.04672 km", SeptanteLocalConversions.execute("unit-length", "5 mi to km"))
        assertEquals("1 lb = 0.45359237 kg", SeptanteLocalConversions.execute("unit-weight", "1 lb to kg"))
        assertEquals("2 l = 2000 ml", SeptanteLocalConversions.execute("unit-volume", "2 l to ml"))
        assertEquals("1 cup = 236.5882365 ml", SeptanteLocalConversions.execute("unit-volume", "1 cup to ml"))
    }

    @Test
    fun `temperature conversion supports celsius fahrenheit and kelvin`() {
        assertEquals("0°C = 32°F", SeptanteLocalConversions.execute("unit-temperature", "0 C to F"))
        assertEquals("32°F = 273.15°K", SeptanteLocalConversions.execute("unit-temperature", "32°F to K"))
        assertNull(SeptanteLocalConversions.execute("unit-temperature", "-300 C to K"))
    }

    @Test
    fun `base conversion supports radix range and hex decimal shorthand`() {
        assertEquals("255 (base 10) = FF (base 16)", SeptanteLocalConversions.execute("unit-base", "255 base 10 to base 16"))
        assertEquals("-10 (base 10) = -1010 (base 2)", SeptanteLocalConversions.execute("unit-base", "-10 base 10 to base 2"))
        assertEquals("255", SeptanteLocalConversions.execute("unit-hex-decimal", "0xFF to decimal"))
        assertEquals("0xFF", SeptanteLocalConversions.execute("unit-hex-decimal", "255 hex"))
        assertNull(SeptanteLocalConversions.execute("unit-base", "10 base 1 to base 2"))
        assertNull(SeptanteLocalConversions.execute("unit-base", "FF base 10 to base 2"))
    }

    @Test
    fun `tax and tip arithmetic round to cents and can split a tip`() {
        assertEquals("Tax: 8\nTotal: 108", SeptanteLocalConversions.execute("finance-tax", "8% on 100"))
        assertEquals("Tax: 8.88\nTotal: 108.88", SeptanteLocalConversions.execute("finance-tax", "8.875% on 100"))
        assertEquals(
            "Tip: 15\nTotal: 115\nPer person (4): 28.75",
            SeptanteLocalConversions.execute("finance-tip", "15% on 100 for 4"),
        )
        assertNull(SeptanteLocalConversions.execute("finance-tax", "-8% on 100"))
    }

    @Test
    fun `loan amortization computes payment interest and total with assumptions`() {
        val result = SeptanteLocalConversions.execute("finance-loan", "100000 at 5% for 360 months").orEmpty()
        assertTrue(result.startsWith("Monthly payment: 536.82"))
        assertTrue(result.contains("Total interest: 93255.2"))
        assertTrue(result.contains("Total paid: 193255.2"))
        assertTrue(result.contains("excludes taxes, fees and insurance"))
        val zeroRate = SeptanteLocalConversions.execute("finance-loan", "1200 at 0% for 12 months").orEmpty()
        assertTrue(zeroRate.startsWith("Monthly payment: 100"))
        assertTrue(zeroRate.contains("Total interest: 0"))
        assertNull(SeptanteLocalConversions.execute("finance-loan", "10000 at 5%"))
        assertNull(SeptanteLocalConversions.execute("finance-loan", "-5 at 5% for 12 months"))
        assertNull(SeptanteLocalConversions.execute("finance-loan", "100 at 5% for 0 months"))
    }

    @Test
    fun `reading time is based on a transparent 200 words per minute estimate`() {
        assertEquals(
            "201 words\nEstimated reading time: 2 min at 200 words/min",
            SeptanteLocalConversions.execute("text-reading-time", "word ".repeat(201)),
        )
        assertTrue(SeptanteLocalConversions.execute("text-reading-time", "")!!.contains("0 min"))
    }
}
