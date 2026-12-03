package dev.septante.ai.security

import dev.septante.ai.model.InputContextSnapshot

/**
 * Guards against sending sensitive input (passwords, PINs, OTPs) to AI providers
 * and trims surrounding text to a bounded context window.
 */
object ContextSanitizer {

    private const val TYPE_MASK_CLASS = 0x0000000f
    private const val TYPE_MASK_VARIATION = 0x00000ff0

    private const val TYPE_CLASS_TEXT = 0x00000001
    private const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    private const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    private const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000e0

    private const val TYPE_CLASS_NUMBER = 0x00000002
    private const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    private val SENSITIVE_HINT_KEYWORDS = listOf(
        "password",
        "passcode",
        "pin",
        "otp",
        "one-time",
        "verification code",
        "security code",
        "cvv",
        "cvc",
    )

    const val DEFAULT_MAX_CONTEXT_CHARS = 1500

    /**
     * Returns true when [snapshot] comes from a password, PIN, or OTP field.
     */
    fun isSensitiveField(snapshot: InputContextSnapshot): Boolean {
        val inputClass = snapshot.inputTypeFlags and TYPE_MASK_CLASS
        val variation = snapshot.inputTypeFlags and TYPE_MASK_VARIATION

        val isPasswordInputType = when (inputClass) {
            TYPE_CLASS_TEXT -> variation == TYPE_TEXT_VARIATION_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_WEB_PASSWORD
            TYPE_CLASS_NUMBER -> variation == TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
        if (isPasswordInputType) return true

        val hint = snapshot.hintText?.lowercase().orEmpty()
        return SENSITIVE_HINT_KEYWORDS.any { keyword -> keyword in hint }
    }

    /**
     * Trims [snapshot] to [maxChars] around the cursor while preserving selected text.
     */
    fun trimContext(
        snapshot: InputContextSnapshot,
        maxChars: Int = DEFAULT_MAX_CONTEXT_CHARS,
    ): InputContextSnapshot {
        val selected = snapshot.selectedText?.take(maxChars)
        val remaining = (maxChars - (selected?.length ?: 0)).coerceAtLeast(0)
        val beforeBudget = (remaining * 2) / 3
        val afterBudget = remaining - beforeBudget

        return snapshot.copy(
            selectedText = selected,
            textBeforeCursor = snapshot.textBeforeCursor.takeLast(beforeBudget),
            textAfterCursor = snapshot.textAfterCursor.take(afterBudget),
        )
    }
}
