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

data class SeptanteOperation(
    val start: Int,
    val end: Int,
    val originalText: String,
    val replacementText: String,
    val beforeContext: String,
    val afterContext: String,
) {
    fun matchesCurrentText(
        selectedText: String,
        textBeforeSelection: String,
        textAfterSelection: String,
    ): Boolean =
        selectedText == replacementText &&
            textBeforeSelection.takeLast(CONTEXT_LENGTH) == beforeContext &&
            textAfterSelection.take(CONTEXT_LENGTH) == afterContext

    companion object {
        private const val CONTEXT_LENGTH = 32

        fun capture(
            start: Int,
            end: Int,
            originalText: String,
            replacementText: String,
            textBeforeSelection: String,
            textAfterSelection: String,
        ) = SeptanteOperation(
            start = start,
            end = end,
            originalText = originalText,
            replacementText = replacementText,
            beforeContext = textBeforeSelection.takeLast(CONTEXT_LENGTH),
            afterContext = textAfterSelection.take(CONTEXT_LENGTH),
        )
    }
}
