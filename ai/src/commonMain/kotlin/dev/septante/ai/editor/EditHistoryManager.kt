package dev.septante.ai.editor

/**
 * Cursor movement and text-editing commands exposed by the Septante navigation bar.
 */
enum class CursorCommand {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    WORD_LEFT,
    WORD_RIGHT,
    LINE_START,
    LINE_END,
    DOC_START,
    DOC_END,
    SELECT_ALL,
    SELECT_WORD,
    DELETE_WORD_BACKWARD,
    CUT,
    COPY,
    PASTE,
}

/**
 * Snapshot of an edit operation for Undo/Redo support.
 */
data class EditHistoryEntry(
    val beforeText: String,
    val afterText: String,
    val label: String,
)

/**
 * Bounded Undo/Redo stack for AI rewrites, voice commits, and keyboard edits.
 */
class EditHistoryManager(
    private val maxEntries: Int = 50,
) {
    private val undoStack = ArrayDeque<EditHistoryEntry>()
    private val redoStack = ArrayDeque<EditHistoryEntry>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun record(beforeText: String, afterText: String, label: String = "Edit") {
        if (beforeText == afterText) return
        if (undoStack.size >= maxEntries) {
            undoStack.removeFirst()
        }
        undoStack.addLast(EditHistoryEntry(beforeText, afterText, label))
        redoStack.clear()
    }

    fun undo(): EditHistoryEntry? {
        val entry = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(entry)
        return entry
    }

    fun redo(): EditHistoryEntry? {
        val entry = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(entry)
        return entry
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
