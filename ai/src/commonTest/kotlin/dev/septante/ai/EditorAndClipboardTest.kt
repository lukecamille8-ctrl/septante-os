package dev.septante.ai

import dev.septante.ai.clipboard.ClipboardRetention
import dev.septante.ai.clipboard.ClipboardVault
import dev.septante.ai.editor.EditHistoryManager
import dev.septante.ai.tools.CaseStyle
import dev.septante.ai.tools.MarkdownStyle
import dev.septante.ai.tools.PowerToolsEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditorAndClipboardTest {

    @Test
    fun `edit history supports undo and redo and clears redo on new edit`() {
        val history = EditHistoryManager()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        history.record("hello", "Hello!", "Fix")
        history.record("Hello!", "Hello there!", "Rewrite")
        assertTrue(history.canUndo)

        val firstUndo = history.undo()
        assertEquals("Hello!", firstUndo?.beforeText)
        assertTrue(history.canRedo)

        val redo = history.redo()
        assertEquals("Hello there!", redo?.afterText)

        history.undo()
        history.record("Hello!", "Hi!", "Concise")
        assertFalse(history.canRedo)
        assertNull(history.redo())
    }

    @Test
    fun `clipboard vault defaults to 1h TTL, expires unpinned clips, and supports multi-clip batch paste`() {
        var now = 1_000_000L
        val vault = ClipboardVault(maxUnpinned = 10, clockMs = { now })
        assertEquals(ClipboardRetention.ONE_HOUR, vault.retention)

        val pinned = vault.add("keep me", id = "p1")!!
        vault.togglePin(pinned.id)
        val temp1 = vault.add("first clip", id = "c1")!!
        val temp2 = vault.add("second clip", id = "c2")!!

        vault.toggleSelect(temp1.id)
        vault.toggleSelect(temp2.id)
        assertEquals("first clip\nsecond clip", vault.getCombinedSelectedText())

        // Advance 1 hour + 1 ms -> unpinned clips expire, pinned remains
        now += 60L * 60L * 1000L + 1L
        val remaining = vault.list()
        assertEquals(1, remaining.size)
        assertEquals("keep me", remaining.first().text)
        assertNull(vault.getCombinedSelectedText())
    }

    @Test
    fun `power tools evaluate math, transform case, redact PII, and format markdown`() {
        assertEquals("4410", PowerToolsEngine.evaluateMath("245 * 18="))
        assertEquals("hello_world", PowerToolsEngine.transformCase("Hello World", CaseStyle.SNAKE))
        assertEquals("helloWorld", PowerToolsEngine.transformCase("hello_world", CaseStyle.CAMEL))
        assertEquals("**hi**", PowerToolsEngine.formatMarkdown("hi", MarkdownStyle.BOLD))
        assertEquals("- [ ] A\n- [ ] B", PowerToolsEngine.toList("A. B", checklist = true))

        val redacted = PowerToolsEngine.redactSecrets("Email me at jane@example.com with key sk-1234567890abcdef1234")
        assertTrue("[REDACTED_EMAIL]" in redacted)
        assertTrue("[REDACTED_KEY]" in redacted)
    }
}
