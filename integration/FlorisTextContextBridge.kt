package dev.septante.ai.android

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import dev.septante.ai.controller.TextContextBridge
import dev.septante.ai.editor.CursorCommand
import dev.septante.ai.model.InputContextSnapshot

/**
 * Full-featured Android [InputConnection] / [EditorInfo] implementation of [TextContextBridge]
 * supporting AI context capture, Undo/Redo, directional cursor navigation, and clipboard actions.
 */
class FlorisTextContextBridge(
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
) : TextContextBridge {

    override fun captureSnapshot(): InputContextSnapshot {
        val ic = inputConnectionProvider()
        val info = editorInfoProvider()

        val selected = ic?.getSelectedText(0)?.toString()
        val before = ic?.getTextBeforeCursor(MAX_CAPTURE_CHARS, 0)?.toString().orEmpty()
        val after = ic?.getTextAfterCursor(MAX_CAPTURE_CHARS / 2, 0)?.toString().orEmpty()

        return InputContextSnapshot(
            selectedText = selected,
            textBeforeCursor = before,
            textAfterCursor = after,
            inputTypeFlags = info?.inputType ?: 0,
            hintText = info?.hintText?.toString(),
            targetPackageName = info?.packageName,
        )
    }

    override fun commitGeneratedText(text: String, replaceSelection: Boolean) {
        val ic = inputConnectionProvider() ?: return
        ic.beginBatchEdit()
        try {
            if (replaceSelection) {
                ic.commitText(text, 1)
            } else {
                val before = ic.getTextBeforeCursor(MAX_CAPTURE_CHARS, 0)?.toString().orEmpty()
                if (before.isNotEmpty()) {
                    ic.deleteSurroundingText(before.length, 0)
                }
                ic.commitText(text, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
    }

    override fun replaceRecentText(expectedCurrentText: String, replacementText: String): Boolean {
        val ic = inputConnectionProvider() ?: return false
        val before = ic.getTextBeforeCursor(expectedCurrentText.length, 0)?.toString().orEmpty()
        if (before != expectedCurrentText) return false
        ic.beginBatchEdit()
        return try {
            ic.deleteSurroundingText(expectedCurrentText.length, 0)
            ic.commitText(replacementText, 1)
            true
        } finally {
            ic.endBatchEdit()
        }
    }

    override fun executeCursorCommand(command: CursorCommand, extendSelection: Boolean) {
        val ic = inputConnectionProvider() ?: return
        val shiftMeta = if (extendSelection) KeyEvent.META_SHIFT_ON else 0

        when (command) {
            CursorCommand.LEFT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_LEFT, shiftMeta)
            CursorCommand.RIGHT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_RIGHT, shiftMeta)
            CursorCommand.UP -> sendKey(ic, KeyEvent.KEYCODE_DPAD_UP, shiftMeta)
            CursorCommand.DOWN -> sendKey(ic, KeyEvent.KEYCODE_DPAD_DOWN, shiftMeta)
            CursorCommand.WORD_LEFT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_LEFT, shiftMeta or KeyEvent.META_CTRL_ON)
            CursorCommand.WORD_RIGHT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_RIGHT, shiftMeta or KeyEvent.META_CTRL_ON)
            CursorCommand.LINE_START -> sendKey(ic, KeyEvent.KEYCODE_MOVE_HOME, shiftMeta)
            CursorCommand.LINE_END -> sendKey(ic, KeyEvent.KEYCODE_MOVE_END, shiftMeta)
            CursorCommand.DOC_START -> sendKey(ic, KeyEvent.KEYCODE_MOVE_HOME, shiftMeta or KeyEvent.META_CTRL_ON)
            CursorCommand.DOC_END -> sendKey(ic, KeyEvent.KEYCODE_MOVE_END, shiftMeta or KeyEvent.META_CTRL_ON)
            CursorCommand.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            CursorCommand.SELECT_WORD -> selectCurrentWord(ic)
            CursorCommand.DELETE_WORD_BACKWARD -> deleteWordBackward(ic)
            CursorCommand.CUT -> ic.performContextMenuAction(android.R.id.cut)
            CursorCommand.COPY -> ic.performContextMenuAction(android.R.id.copy)
            CursorCommand.PASTE -> ic.performContextMenuAction(android.R.id.paste)
        }
    }

    private fun sendKey(ic: InputConnection, keyCode: Int, metaState: Int) {
        val now = android.os.SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    private fun selectCurrentWord(ic: InputConnection) {
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
        val text = extracted.text ?: return
        val cursor = extracted.selectionStart.coerceIn(0, text.length)
        var start = cursor
        var end = cursor
        while (start > 0 && !text[start - 1].isWhitespace()) start--
        while (end < text.length && !text[end].isWhitespace()) end++
        ic.setSelection(start, end)
    }

    private fun deleteWordBackward(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = before.length - idx
        if (deleteCount > 0) {
            ic.deleteSurroundingText(deleteCount, 0)
        }
    }

    companion object {
        private const val MAX_CAPTURE_CHARS = 1500
    }
}
