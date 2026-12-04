# Septante feature status

The 250-entry inventory records the requested 200 F-items and 50 B-items, but some overlap or elaborate the master specification rather than being net-new. Its current verification roll-up is maintained in `docs/FEATURE_INVENTORY_250.md`; `docs/MASTER_SPEC_TRACEABILITY.md` contains a line-by-line status for each checked requirement.

| Capability | Status | Notes |
|---|---|---|
| Native keyboard text entry | Implemented | Preserved from FlorisBoard |
| Septante Dock shell | Implemented | Local P0 actions |
| Septante Result Window | Implemented | Shared embedded IME surface |
| Uppercase/lowercase/trim | Implemented | Local transformations; Trim removes leading/trailing whitespace |
| Decimal calculator | Implemented | Precedence and parentheses |
| Percentage of / change | Implemented | Local deterministic commands: `percent 20% of 50` and `percent change from 50 to 60` |
| Insert/Replace | Implemented | Uses host `InputConnection`; fails closed when the original range is unavailable or changed |
| Preview before writing | Implemented | Result is shown before a separate Insert or Replace action |
| Context-checked undo | Implemented | Requires the inserted result and nearby editor text to match; host-editor integration remains untested |
| Saved result shelf | Implemented | Explicit local save; browse, preview, remove, clear, retain up to 20 items |
| Clipboard history | Existing Android capability | Uses FlorisBoard's clipboard history; internal clipboard mode and a separate read opt-in (off by default) are required; reads are suppressed in incognito/password fields |
| Title/sentence case | Implemented | Local deterministic formatting |
| Bullets and whitespace cleanup | Implemented | Cleanup collapses runs of Unicode whitespace and removes leading/trailing whitespace |
| Word and character counts | Implemented | Preview-only counts; characters are Unicode code points, and word boundaries use a Unicode letter/number rule |
| Offline text toolbox | Implemented | Searchable local actions for statistics, line/word cleanup and sorting, slugging, email/URL/phone extraction, JSON formatting, Markdown stripping, tracking-parameter removal, Base64/URL encoding, SHA-256 and UUID generation |
| Local conversion and estimate tools | Implemented | Searchable preview actions for length/weight/volume/temperature/base conversions, tax/tip arithmetic, and a 200-words/minute reading-time estimate |
| Local date/time tools | Implemented | Searchable preview actions for ISO date differences/arithmetic, IANA time-zone conversion, and explicit Unix/ISO timestamp conversion |
| Local file-size and color conversion | Implemented | Numeric SI/IEC file-size conversions and hex/RGB-to-HSL conversions (six-digit and three-digit hex), plus a text-only color preview with WCAG luminance and contrast ratios; does not inspect files or render a color swatch |
| CSV, Markdown table, and XML conversion | Implemented | Local RFC-style CSV parsing to Markdown table preview, Markdown table-to-CSV formatting, and secure XML formatting; malformed input fails closed |
| Unicode/invisible-character inspection | Implemented | Searchable local preview lists Unicode code points and reveals common format/bidirectional controls without modifying source text |
| Local preview tools | Implemented | Searchable on-device previews for RTL isolation, locale-aware case/number/date/sort, duration arithmetic, line diff, secret/JSON/header redaction, bounded regex testing, five-field cron schedules and DPI/PPI conversion; syntax tools show a usage hint when input does not match |
| Loan amortization preview | Implemented | Local fixed-rate equal-payment calculation: monthly payment, total interest and total paid with a stated exclusion note; no schedule table, taxes, fees or currency selection |
| Address format preview | Implemented | Envelope/form line layout for US, GB, DE, FR, JP, CA and AU from explicit key/value input; no geocoding, postal lookup or validation, and unsupported countries fail closed |
| Plain text to Markdown and table preview | Implemented | Paragraph joining with ATX heading and bullet/numbering normalization, plus an aligned plain-text grid for simple pipe tables; not a full Markdown renderer or spec implementation |
| Developer text tools | Implemented | SQL clause formatting, ISO/logcat log line alignment, stack trace frame summary, and static shell/SQL injection pattern scans; scans execute nothing and state that a clean result is not a guarantee |
| Selected-text size limits | Implemented | Local request/input/output operations are capped at 32,768 UTF-16 code units and reject oversized or stale replace sources |
| Account settings | Implemented | Settings and keyboard Dock entry points; signed-in state is restored on the keyboard surface |
| Secure account session | Implemented | Android Keystore ciphertext; no password persistence |
| Account provider | Blocked | No existing provider/base URL configured in the repository |
| Behavior personalization | Implemented | Opt-in local action-ID counters rank three fixed Dock actions; suggestions are appended after stable controls |
| Privacy reset | Implemented | Resets opt-in preferences |
| Septante content telemetry | Not collected | No raw text, keystroke, clipboard, or audio telemetry path |
| Central Result Window assistant | Implemented | Local commands and conversation-style request UI |
| Searchable action catalog | Implemented | Dock Actions displays category/availability results in the Result Window; actions still require separate explicit controls or commands |
| Web search handoff | Implemented | Explicit Google browser action |
| Maps handoff | Implemented | Explicit Android Maps intent |
| Music handoff | Implemented | Installed Spotify or web-provider fallback |
| Complex local math | Implemented | Powers, roots, trig, logs and constants |
| Image generation | Blocked | No configured image provider |
| Emoji palette | Implemented | Existing offline emoji picker retained |
| System voice input | Implemented | Hands off to Android's configured voice IME |
| GIF search | Blocked | No GIF provider or insertion service configured |
| Stickers | Blocked | No sticker provider configured; no fake gallery shown |
| Copy result | Implemented | Android clipboard |
| Translation | Not started | No provider configured |
| Cloud AI | Not started | No server or disclosure flow |
| Third-party Skills | Not started | Extension architecture needs separate design |
| iOS companion app and keyboard extension | Not implemented | No Apple targets or shared multiplatform module; see `PLATFORM_SUPPORT.md` |
