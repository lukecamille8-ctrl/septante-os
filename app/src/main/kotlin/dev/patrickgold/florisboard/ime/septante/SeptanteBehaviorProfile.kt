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

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object SeptanteBehaviorProfile {
    private const val PREFS = "septante_behavior_profile"
    private val supportedDockActions = setOf("calculate", "uppercase", "lowercase")
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts = _counts.asStateFlow()

    fun recommendedDockAction(counts: Map<String, Int>): String? = counts.entries
        .asSequence()
        .filter { it.key in supportedDockActions && it.value > 0 }
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()
        ?.key

    fun load(context: Context) {
        _counts.value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .all
            .filterKeys { it.startsWith("action:") }
            .mapKeys { it.key.removePrefix("action:") }
            .mapValues { (it.value as? Int) ?: 0 }
    }

    fun record(context: Context, actionId: String, enabled: Boolean) {
        if (!enabled) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = "action:$actionId"
        val count = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, count).apply()
        _counts.value = _counts.value + (actionId to count)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        _counts.value = emptyMap()
    }
}
