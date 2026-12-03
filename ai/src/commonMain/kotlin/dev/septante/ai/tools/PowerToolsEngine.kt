package dev.septante.ai.tools

/**
 * Target casing styles for the Case & Format Cycler.
 */
enum class CaseStyle(val label: String) {
    LOWER("lower"),
    UPPER("UPPER"),
    TITLE("Title"),
    SNAKE("snake_case"),
    CAMEL("camelCase"),
}

/**
 * Markdown & code wrapping styles.
 */
enum class MarkdownStyle(val label: String) {
    BOLD("**Bold**"),
    INLINE_CODE("`Code`"),
    CODE_BLOCK("```Block```"),
    QUOTE("> Quote"),
}

/**
 * Live readability / length metrics for the active input text.
 */
data class TextMetrics(
    val words: Int,
    val chars: Int,
    val smsSegments: Int,
)

/**
 * Cross-platform offline Power Tools engine shared by Android and iOS:
 * math evaluation, case cycling, markdown wrapping, bullet/checklist conversion,
 * PII/secret redaction, slash-command snippets, and readability metrics.
 */
object PowerToolsEngine {

    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val PHONE_REGEX = Regex("""\+?\d[\d\s\-()]{7,}\d""")
    private val API_KEY_REGEX = Regex("""\b(AIza[0-9A-Za-z\-_]{20,}|sk-[0-9A-Za-z]{16,}|ghp_[0-9A-Za-z]{20,})\b""")
    private val CARD_REGEX = Regex("""\b(?:\d[ -]*?){13,16}\b""")

    fun analyzeText(text: String): TextMetrics {
        val trimmed = text.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("""\s+""")).size
        val chars = text.length
        val sms = if (chars == 0) 0 else ((chars - 1) / 160) + 1
        return TextMetrics(words = words, chars = chars, smsSegments = sms)
    }

    fun transformCase(text: String, style: CaseStyle): String {
        if (text.isBlank()) return text
        val words = text.trim().split(Regex("""[\s_\-]+""")).filter { it.isNotEmpty() }
        return when (style) {
            CaseStyle.LOWER -> text.lowercase()
            CaseStyle.UPPER -> text.uppercase()
            CaseStyle.TITLE -> words.joinToString(" ") { w ->
                w.lowercase().replaceFirstChar { it.titlecase() }
            }
            CaseStyle.SNAKE -> words.joinToString("_") { it.lowercase() }
            CaseStyle.CAMEL -> words.mapIndexed { idx, w ->
                val lower = w.lowercase()
                if (idx == 0) lower else lower.replaceFirstChar { it.titlecase() }
            }.joinToString("")
        }
    }

    fun formatMarkdown(text: String, style: MarkdownStyle): String = when (style) {
        MarkdownStyle.BOLD -> "**$text**"
        MarkdownStyle.INLINE_CODE -> "`$text`"
        MarkdownStyle.CODE_BLOCK -> "```\n$text\n```"
        MarkdownStyle.QUOTE -> text.lines().joinToString("\n") { "> $it" }
    }

    fun toList(text: String, checklist: Boolean): String {
        val prefix = if (checklist) "- [ ] " else "- "
        val parts = text.lines()
            .flatMap { it.split(Regex("""(?<=[.!?])\s+""")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return parts.joinToString("\n") { "$prefix$it" }
    }

    fun redactSecrets(text: String): String {
        var out = API_KEY_REGEX.replace(text, "[REDACTED_KEY]")
        out = EMAIL_REGEX.replace(out, "[REDACTED_EMAIL]")
        out = CARD_REGEX.replace(out, "[REDACTED_CARD]")
        out = PHONE_REGEX.replace(out, "[REDACTED_PHONE]")
        return out
    }

    /**
     * Evaluates basic arithmetic expressions (`+`, `-`, `*`, `/`, `%`, parentheses).
     * Returns formatted result string or null if [rawExpression] is not a valid math expression.
     */
    fun evaluateMath(rawExpression: String): String? {
        val expr = rawExpression.trim().removeSuffix("=").replace(" ", "")
        if (expr.isEmpty() || expr.none { it in "+-*/%" }) return null
        return try {
            val value = MathParser(expr).parseExpression()
            if (value.isNaN() || value.isInfinite()) return null
            if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
        } catch (_: Throwable) {
            null
        }
    }

    fun defaultSnippets(): Map<String, String> = mapOf(
        "/shrug" to "¯\\_(ツ)_/¯",
        "/meet" to "Let's sync on a quick call — what time works best for you?",
        "/sig" to "Best regards,\nSent via Septante",
        "/thanks" to "Thank you so much for your help!",
    )

    private class MathParser(private val s: String) {
        private var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> { pos++; x /= parseFactor() }
                    '%' -> { pos++; x %= parseFactor() }
                    else -> break
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpression()
                require(pos < s.length && s[pos] == ')') { "Missing )" }
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            require(pos > start) { "Unexpected char at $pos" }
            return s.substring(start, pos).toDouble()
        }
    }
}
