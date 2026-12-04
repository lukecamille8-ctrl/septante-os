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

import java.util.Locale

enum class SeptanteActionAvailability {
    AVAILABLE,
    EXTERNAL_APP,
    PROVIDER_REQUIRED,
}

data class SeptanteAction(
    val id: String,
    val name: String,
    val category: String,
    val availability: SeptanteActionAvailability,
    val keywords: Set<String>,
)

object SeptanteActionCatalog {
    val actions = listOf(
        SeptanteAction("web-search", "Web search", "Research", SeptanteActionAvailability.EXTERNAL_APP, setOf("web", "google", "search")),
        SeptanteAction("maps-search", "Open Maps", "Location", SeptanteActionAvailability.EXTERNAL_APP, setOf("maps", "directions", "address", "location")),
        SeptanteAction("music-search", "Search music", "Media", SeptanteActionAvailability.EXTERNAL_APP, setOf("music", "song", "album", "artist", "spotify")),
        SeptanteAction("emoji-picker", "Emoji picker", "Media", SeptanteActionAvailability.AVAILABLE, setOf("emoji", "emoticon", "smiley")),
        SeptanteAction("voice-input", "System voice input", "Voice", SeptanteActionAvailability.EXTERNAL_APP, setOf("voice", "dictation", "speech")),
        SeptanteAction("gif-picker", "GIF search", "Media", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("gif", "animated", "search")),
        SeptanteAction("sticker-picker", "Sticker search", "Media", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("sticker", "stickers")),
        SeptanteAction("math-calculate", "Complex math", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("math", "equation", "calculate", "sqrt", "trigonometry")),
        SeptanteAction("math-percent-of", "Percentage of", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("percent", "percentage", "of", "amount")),
        SeptanteAction("math-percent-change", "Percentage change", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("percent", "percentage", "change", "increase", "decrease")),
        SeptanteAction("text-uppercase", "Uppercase", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "case", "upper")),
        SeptanteAction("text-lowercase", "Lowercase", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "case", "lower")),
        SeptanteAction("text-whitespace-cleanup", "Clean whitespace", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "whitespace", "spaces", "format")),
        SeptanteAction("text-word-count", "Word count", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "words", "count", "statistics")),
        SeptanteAction("text-character-count", "Character count", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "characters", "count", "statistics")),
        SeptanteAction("text-analyze", "Text statistics", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "words", "lines", "sentences", "paragraphs", "bytes", "statistics")),
        SeptanteAction("text-deduplicate-lines", "Unique lines", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "deduplicate", "duplicates", "lines")),
        SeptanteAction("text-sort-lines", "Sort lines A-Z", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "sort", "lines", "ascending")),
        SeptanteAction("text-sort-lines-desc", "Sort lines Z-A", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "sort", "lines", "descending")),
        SeptanteAction("text-deduplicate-words", "Unique words", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "deduplicate", "duplicates", "words")),
        SeptanteAction("text-slug", "Create slug", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "slug", "url")),
        SeptanteAction("text-extract-emails", "Extract emails", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("text", "email", "extract")),
        SeptanteAction("text-extract-urls", "Extract URLs", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("text", "url", "links", "extract")),
        SeptanteAction("text-extract-phones", "Extract phone numbers", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("text", "phone", "telephone", "extract")),
        SeptanteAction("text-json-format", "Format JSON", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("json", "format", "validate")),
        SeptanteAction("text-markdown-plain", "Markdown to plain text", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("markdown", "plain", "format")),
        SeptanteAction("text-remove-tracking", "Remove URL trackers", "Research", SeptanteActionAvailability.AVAILABLE, setOf("url", "tracking", "privacy", "clean")),
        SeptanteAction("text-base64-encode", "Base64 encode", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("base64", "encode")),
        SeptanteAction("text-base64-decode", "Base64 decode", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("base64", "decode")),
        SeptanteAction("text-url-encode", "URL encode", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("url", "encode")),
        SeptanteAction("text-url-decode", "URL decode", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("url", "decode")),
        SeptanteAction("text-sha256", "SHA-256", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("hash", "sha256", "developer")),
        SeptanteAction("text-uuid", "Generate UUID", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("uuid", "identifier", "generate")),
        SeptanteAction("text-reading-time", "Reading time", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "reading", "time", "estimate")),
        SeptanteAction("unit-length", "Length conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("unit", "convert", "length", "distance")),
        SeptanteAction("unit-weight", "Weight conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("unit", "convert", "weight", "mass")),
        SeptanteAction("unit-volume", "Volume conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("unit", "convert", "volume")),
        SeptanteAction("unit-temperature", "Temperature conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("unit", "convert", "temperature")),
        SeptanteAction("unit-base", "Number base conversion", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("base", "binary", "octal", "decimal", "hex", "convert")),
        SeptanteAction("unit-hex-decimal", "Hex and decimal", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("hex", "decimal", "convert")),
        SeptanteAction("finance-tax", "Tax calculation", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("tax", "percentage", "finance")),
        SeptanteAction("finance-tip", "Tip calculation", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("tip", "percentage", "split", "finance")),
        SeptanteAction("text-date-difference", "Date difference", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("date", "difference", "days", "calendar")),
        SeptanteAction("text-date-add", "Date arithmetic", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("date", "add", "subtract", "calendar")),
        SeptanteAction("text-time-zone", "Time zone conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("time", "timezone", "zone", "convert")),
        SeptanteAction("text-timestamp", "Timestamp conversion", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("timestamp", "unix", "epoch", "utc", "convert")),
        SeptanteAction("file-size-convert", "File-size conversion", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("file", "size", "bytes", "kib", "mib", "convert")),
        SeptanteAction("color-convert", "Color conversion", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("color", "hex", "rgb", "hsl", "convert")),
        SeptanteAction("color-preview", "Color contrast preview", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("color", "hex", "contrast", "accessibility", "preview")),
        SeptanteAction("text-csv-table", "CSV to table", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("csv", "table", "spreadsheet", "format")),
        SeptanteAction("text-table-csv", "Table to CSV", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("table", "csv", "export", "format")),
        SeptanteAction("text-xml-format", "Format XML", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("xml", "format", "validate")),
        SeptanteAction("text-unicode-inspect", "Unicode inspector", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("unicode", "codepoint", "character", "inspect")),
        SeptanteAction("text-invisible-view", "Reveal invisible characters", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("unicode", "invisible", "bidi", "direction", "inspect")),
        SeptanteAction("text-rtl-isolate", "Isolate RTL text", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("rtl", "bidi", "isolate", "direction")),
        SeptanteAction("text-locale-case", "Locale case", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("locale", "case", "capitalize", "title")),
        SeptanteAction("text-locale-number", "Locale number", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("locale", "number", "format")),
        SeptanteAction("text-locale-date", "Locale date", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("locale", "date", "format")),
        SeptanteAction("text-locale-sort", "Locale sort", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("locale", "sort", "collation")),
        SeptanteAction("text-duration", "Duration arithmetic", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("duration", "time", "hours", "minutes")),
        SeptanteAction("text-diff", "Line diff", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("diff", "compare", "lines")),
        SeptanteAction("text-redact-secrets", "Redact secret patterns", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("redact", "secret", "token", "password")),
        SeptanteAction("text-redact-json", "Redact JSON secrets", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("redact", "json", "secret", "log")),
        SeptanteAction("text-redact-headers", "Redact HTTP headers", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("redact", "http", "header", "authorization")),
        SeptanteAction("text-regex-test", "Test regex", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("regex", "pattern", "match")),
        SeptanteAction("text-cron", "Cron preview", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("cron", "schedule", "time")),
        SeptanteAction("unit-dpi", "DPI conversion", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("dpi", "ppi", "pixel", "convert")),
        SeptanteAction("finance-loan", "Loan amortization", "Calculator", SeptanteActionAvailability.AVAILABLE, setOf("loan", "amortization", "interest", "repayment", "finance")),
        SeptanteAction("text-sql-format", "Format SQL", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("sql", "format", "query", "database")),
        SeptanteAction("text-log-format", "Format log lines", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("log", "format", "logcat", "debug")),
        SeptanteAction("text-stack-trace", "Stack trace summary", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("stack", "trace", "exception", "crash", "error")),
        SeptanteAction("text-shell-safety", "Shell safety scan", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("shell", "safety", "command", "security", "scan")),
        SeptanteAction("text-sql-injection", "SQL injection scan", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("sql", "injection", "security", "vulnerability", "scan")),
        SeptanteAction("text-address-format", "Address format", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("address", "envelope", "postal", "format", "mail")),
        SeptanteAction("text-to-markdown", "To Markdown", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("markdown", "format", "heading", "list")),
        SeptanteAction("text-md-preview", "Markdown table preview", "Developer", SeptanteActionAvailability.AVAILABLE, setOf("markdown", "table", "preview", "format")),
        SeptanteAction("text-bullets", "To bullets", "Writing", SeptanteActionAvailability.AVAILABLE, setOf("text", "bullets", "list")),
        SeptanteAction("clipboard-copy", "Copy result", "Clipboard", SeptanteActionAvailability.AVAILABLE, setOf("copy", "clipboard")),
        SeptanteAction("clipboard-save", "Save locally", "Notes", SeptanteActionAvailability.AVAILABLE, setOf("save", "note", "local")),
        SeptanteAction("share-result", "Share result", "Communication", SeptanteActionAvailability.EXTERNAL_APP, setOf("share", "send")),
        SeptanteAction("image-generation", "Image generation", "Media", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("image", "art", "generate")),
        SeptanteAction("voice-transcription", "Voice transcription", "Voice", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("voice", "dictation", "transcript")),
        SeptanteAction("translation", "Translation", "Language", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("translate", "language")),
        SeptanteAction("cloud-chat", "Cloud assistant", "Assistant", SeptanteActionAvailability.PROVIDER_REQUIRED, setOf("ai", "assistant", "chat")),
        SeptanteAction("calendar-event", "Calendar event", "Productivity", SeptanteActionAvailability.EXTERNAL_APP, setOf("calendar", "event", "reminder")),
    )

    fun search(query: String): List<SeptanteAction> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return actions
        val terms = normalized.split(Regex("\\s+"))
        return actions.filter { action ->
            val haystack = (action.name + " " + action.category + " " + action.keywords.joinToString(" "))
                .lowercase(Locale.ROOT)
            terms.all { haystack.contains(it) }
        }
    }
}
