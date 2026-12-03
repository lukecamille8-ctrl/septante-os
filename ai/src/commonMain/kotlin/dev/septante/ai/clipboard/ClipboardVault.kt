package dev.septante.ai.clipboard

import dev.septante.ai.platform.currentTimeMillis

/**
 * Preset retention durations for unpinned clipboard entries (default: 1 hour).
 */
enum class ClipboardRetention(val label: String, val durationMs: Long?) {
    FIFTEEN_MINUTES("15m", 15L * 60L * 1000L),
    ONE_HOUR("1h", 60L * 60L * 1000L),
    TWENTY_FOUR_HOURS("24h", 24L * 60L * 60L * 1000L),
    FOREVER("Forever", null),
}

/**
 * Clipboard item stored in Septante's multi-clip vault.
 */
data class ClipboardEntry(
    val id: String,
    val text: String,
    val isPinned: Boolean = false,
    val createdAtMs: Long = currentTimeMillis(),
    val expiresAtMs: Long? = null,
)

/**
 * Multi-clip, TTL-aware clipboard manager.
 * Defaults to a 1-hour expiration for unpinned clips; pinned clips never expire.
 */
class ClipboardVault(
    private val maxUnpinned: Int = 50,
    private val clockMs: () -> Long = { currentTimeMillis() },
) {
    private val entries = mutableListOf<ClipboardEntry>()
    private val selectedIds = linkedSetOf<String>()

    var retention: ClipboardRetention = ClipboardRetention.ONE_HOUR
        private set

    fun setRetention(newRetention: ClipboardRetention) {
        retention = newRetention
        val now = clockMs()
        for (i in entries.indices) {
            val e = entries[i]
            if (!e.isPinned) {
                entries[i] = e.copy(
                    expiresAtMs = newRetention.durationMs?.let { e.createdAtMs + it },
                )
            }
        }
        pruneExpired(now)
    }

    fun list(): List<ClipboardEntry> {
        pruneExpired(clockMs())
        return entries.sortedWith(
            compareByDescending<ClipboardEntry> { it.isPinned }
                .thenByDescending { it.createdAtMs }
        )
    }

    fun add(text: String, id: String = clockMs().toString()): ClipboardEntry? {
        val now = clockMs()
        pruneExpired(now)
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null

        val existing = entries.firstOrNull { it.text == cleaned }
        val expiry = retention.durationMs?.let { now + it }
        if (existing != null) {
            val refreshed = existing.copy(
                createdAtMs = now,
                expiresAtMs = if (existing.isPinned) null else expiry,
            )
            entries.remove(existing)
            entries.add(0, refreshed)
            return refreshed
        }

        val entry = ClipboardEntry(
            id = id,
            text = cleaned,
            isPinned = false,
            createdAtMs = now,
            expiresAtMs = expiry,
        )
        entries.add(0, entry)
        trimUnpinned()
        return entry
    }

    fun toggleSelect(id: String): Set<String> {
        if (!selectedIds.add(id)) {
            selectedIds.remove(id)
        }
        return selectedIds.toSet()
    }

    fun getSelectedIds(): Set<String> = selectedIds.toSet()

    fun clearSelection() {
        selectedIds.clear()
    }

    /**
     * Combines all selected clips in selection order using [separator] for multi-clip paste.
     */
    fun getCombinedSelectedText(separator: String = "\n"): String? {
        pruneExpired(clockMs())
        val byId = entries.associateBy { it.id }
        val texts = selectedIds.mapNotNull { byId[it]?.text }
        return if (texts.isEmpty()) null else texts.joinToString(separator)
    }

    fun togglePin(id: String) {
        val idx = entries.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val current = entries[idx]
            val nowPinned = !current.isPinned
            entries[idx] = current.copy(
                isPinned = nowPinned,
                expiresAtMs = if (nowPinned) null else retention.durationMs?.let { clockMs() + it },
            )
        }
    }

    fun remove(id: String) {
        entries.removeAll { it.id == id }
        selectedIds.remove(id)
    }

    fun clearUnpinned() {
        val toRemove = entries.filter { !it.isPinned }.map { it.id }.toSet()
        entries.removeAll { !it.isPinned }
        selectedIds.removeAll(toRemove)
    }

    fun pruneExpired(nowMs: Long = clockMs()) {
        val expiredIds = entries
            .filter { !it.isPinned && it.expiresAtMs != null && nowMs >= it.expiresAtMs }
            .map { it.id }
            .toSet()
        if (expiredIds.isNotEmpty()) {
            entries.removeAll { it.id in expiredIds }
            selectedIds.removeAll(expiredIds)
        }
    }

    private fun trimUnpinned() {
        val unpinned = entries.filter { !it.isPinned }
        if (unpinned.size > maxUnpinned) {
            val toDrop = unpinned.drop(maxUnpinned)
            val dropIds = toDrop.map { it.id }.toSet()
            entries.removeAll(toDrop.toSet())
            selectedIds.removeAll(dropIds)
        }
    }
}
