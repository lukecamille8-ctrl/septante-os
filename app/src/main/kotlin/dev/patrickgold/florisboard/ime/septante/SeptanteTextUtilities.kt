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

object SeptanteTextLimits {
    const val MAX_TEXT_LENGTH = 32_768

    fun allowsTransform(source: String, output: String): Boolean =
        source.length <= MAX_TEXT_LENGTH && output.length <= MAX_TEXT_LENGTH

    fun allowsInsert(selectedText: String, output: String): Boolean =
        selectedText.length <= MAX_TEXT_LENGTH && output.length <= MAX_TEXT_LENGTH

    fun allowsReplace(expectedOriginal: String, actualOriginal: String, output: String): Boolean =
        expectedOriginal == actualOriginal &&
            actualOriginal.length <= MAX_TEXT_LENGTH &&
            output.length <= MAX_TEXT_LENGTH
}

data class SeptanteTextStats(
    val words: Int,
    val characters: Int,
)

object SeptanteTextAnalysis {
    private val wordPattern = Regex(
        """[\p{L}\p{N}][\p{L}\p{N}\p{M}]*(?:['’][\p{L}\p{N}][\p{L}\p{N}\p{M}]*)*""",
    )

    fun analyze(text: String): SeptanteTextStats? {
        if (text.length > SeptanteTextLimits.MAX_TEXT_LENGTH) return null
        val words = wordPattern.findAll(text).count()
        val characters = text.codePointCount(0, text.length)
        return SeptanteTextStats(words = words, characters = characters)
    }
}
