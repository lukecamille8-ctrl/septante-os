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

object SeptanteSavedResults {
    const val MAX_RESULTS = 20
    const val MAX_RESULT_LENGTH = SeptanteTextLimits.MAX_TEXT_LENGTH

    fun normalize(results: List<String>): List<String> =
        results.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_RESULTS)
            .toList()

    fun save(results: List<String>, result: String): List<String> {
        val normalized = normalize(results)
        if (result.isBlank() || result.length > MAX_RESULT_LENGTH) return normalized
        return (listOf(result) + normalized.filterNot { it == result }).take(MAX_RESULTS)
    }

    fun remove(results: List<String>, result: String): List<String> =
        normalize(results).filterNot { it == result }
}
