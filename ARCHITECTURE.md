# Septante — AI-Native Keyboard OS (FlorisBoard Base)

**Goal:** Transform FlorisBoard (Kotlin + Jetpack Compose Android IME) into **Septante**, an AI-native keyboard with a hybrid execution model (Cloud Gemini API + optional on-device fallback).

---

## 1. Core Architectural Mapping (FlorisBoard → Septante)

FlorisBoard uses a Unidirectional Data Flow (UDF) around `FlorisImeService`, Kotlin `StateFlow`, and Jetpack Compose UI layers:

| FlorisBoard Layer | Responsibility | Septante AI Extension |
|---|---|---|
| `FlorisImeService` (`InputMethodService`) | Lifecycle, `InputConnection`, cursor/selection state | Reads active text context (`getTextBeforeCursor`, `getSelectedText`, `EditorInfo`) safely and dispatches AI text replacements |
| `KeyboardUiState` / Managers (`StateFlow`) | Single source of truth for keyboard UI & modes | Add `AiUiState` (active mode, streaming output, pending diff/preview, selected tone/prompt, provider status) |
| Jetpack Compose Smartbar / Strip | Top bar above keys (candidates, clipboard, actions) | **Septante AI Bar**: quick-action chips (Rewrite, Tone, Fix Grammar, Translate, Custom Prompt, Voice AI) + inline preview card |
| `ime/` & `lib/` modules | Platform-independent logic & text processing | New `ai/` module (`AiRouter`, `GeminiCloudProvider`, `OnDeviceProvider`, `PromptRegistry`, `ContextSanitizer`) |
| `app/` Settings UI | User preferences & add-on config | **Septante AI Settings**: API key / auth, model selection, hybrid routing rules, privacy/PII redaction toggles, custom prompt library |

---

## 2. Hybrid AI Execution Layer (`ai/` module)

```text
User Action (Smartbar / Selection / Voice)
        │
        ▼
  [ContextSanitizer]  ──► Checks EditorInfo (skips password/PIN/OTP fields!)
        │
        ▼
    [AiRouter]
     ├──► Online & Cloud enabled  ──► GeminiCloudProvider (streaming SSE / generateContent)
     └──► Offline / Local-only    ──► OnDeviceProvider (Android AICore / Gemini Nano or llama.cpp)
        │
        ▼
  [AiUiState (StateFlow)] ──► Compose Preview / Diff Strip ──► InputConnection.commitText / setComposingText
```

### Privacy & Safety Guardrails (Non-Negotiable for an IME)
- **Sensitive Field Detection:** Never send text to cloud AI when `EditorInfo.inputType` indicates `TYPE_TEXT_VARIATION_PASSWORD`, `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_PASSWORD`, or OTP/autofill hints.
- **Scoped Context Window:** Only read the minimal surrounding text needed (e.g., current sentence/paragraph or user-selected text), never full app history.
- **Explicit Preview Before Replace:** Show AI rewrites/translations in an inline preview strip with **Accept / Regenerate / Cancel** before mutating the target app's `InputConnection`.

---

## 3. Priority Feature Roadmap

### Phase 1 — Foundation & AI Bar
1. **Scaffold `ai/` module** with `AiProvider` interface, `AiRouter` (cloud + fallback), and `ContextSanitizer`.
2. **Septante AI Smartbar** (Jetpack Compose) in the top strip:
   - **Rewrite / Fix Grammar**
   - **Tone Shift** (Casual, Concise, Professional, Friendly)
   - **Translate** (quick language toggle)
   - **Custom Prompt** (one-tap saved prompts + ad-hoc prompt input inside the keyboard)
3. **Settings screen** for Gemini API configuration, hybrid fallback toggle, and custom prompt management.

### Phase 2 — Context-Aware Autocomplete & Smart Replies
1. **Inline Ghost Text / Smart Suggestions:** Debounced context-aware next-phrase completion in the candidate strip.
2. **Smart Reply Chips:** When an empty reply box is focused after reading context (or pasted/copied message), surface 2–3 one-tap contextual replies.

### Phase 3 — AI Voice Dictation & Cleanup
1. **Audio Capture + Transcription** (Android `SpeechRecognizer` / Whisper / Gemini multimodal audio).
2. **Post-Dictation AI Pass:** Automatically remove filler words, fix punctuation/formatting, and optionally apply a selected tone or structure (e.g., bullet points or email draft).

---

## 4. Next Step: Populate the Repository
Once `florisboard/florisboard` is imported into `lukecamille8-ctrl/septante` (or `septante-os`), we can clone it locally, verify the Gradle build (`./gradlew assembleDebug`), and begin Phase 1.
