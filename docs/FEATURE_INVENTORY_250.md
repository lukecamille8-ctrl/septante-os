# Septante additional feature inventory

This inventory tracks 200 additional implementation capabilities (F201–F400) and 50 behavior-adaptive capabilities (B401–B450) against the full Septante product requirements. Some entries overlap or elaborate master-spec requirements rather than being net-new; `docs/MASTER_SPEC_TRACEABILITY.md` maps the full master checklist and flags material overlaps. The inventory reconciles against existing FlorisBoard behavior and does not claim platform parity or backend completion. It is a planning inventory, not evidence that every listed feature is implemented; the Verification column records current evidence/status for each item. The Phase column is product priority; planned labels in Verification indicate the current implementation queue and may differ where an item is deferred or pulled forward. Status labels are **Implemented**, **Tested**, **In progress**, **P0 planned**, **P1 planned**, **P2 planned**, **Blocked**, or **Deferred**; short evidence or limitations may follow a label.

Current verification roll-up: **46 implemented, 78 tested, 125 planned, and 1 blocked** (250 unique IDs). This inventory is not evidence that all master-spec requirements are complete; see the separate 197-item traceability matrix.

## Additional 200

| ID | Phase | Feature | Dependencies | Verification |
|---|---|---|---|---|
| F201 | P0 | Adaptive extra-wide key sizing | Compose keyboard sizing | P0 planned |
| F202 | P0 | Accessibility target-size preview | Android resources | P0 planned |
| F203 | P0 | Per-field password-mode lock | Editor input attributes | P0 planned |
| F204 | P0 | Selection to Result Window handoff | Editor selection snapshot | Implemented |
| F205 | P0 | Explicit Replace-selection confirmation | Result Window actions | Implemented; separate Replace action follows preview |
| F206 | P0 | Exact Insert undo | Transaction snapshot | Tested; host integration untested |
| F207 | P0 | Exact Replace undo | Transaction snapshot | Tested; host integration untested |
| F208 | P0 | Text-transform preview | Local transformer | Implemented; host integration untested |
| F209 | P0 | Calculator decimal arithmetic | Local parser | Tested; local unit tests |
| F210 | P0 | Percentage-of helper in calculator | Decimal parser | Tested; e.g. 20% of 50 |
| F211 | P0 | Calculator result history pinning | Local history store | P1 planned |
| F212 | P0 | Dock collapse persistence | Preference store | P0 planned |
| F213 | P0 | Stable pinned Dock slots | Smartbar arrangement | P0 planned |
| F214 | P0 | Searchable Dock action catalog | Action catalog | Implemented; Dock Actions opens a searchable catalog in the Result Window |
| F215 | P0 | One-step return to typing | Result Window close | Implemented |
| F216 | P0 | Back-key Result Window dismissal | IME lifecycle | P0 planned |
| F217 | P0 | Press-safe result copy | Android clipboard | Implemented; previewed result copies only on explicit tap and is size-limited |
| F218 | P0 | Clipboard text preview redaction | Clipboard privacy settings | Implemented; sensitive clips use Android metadata and redacted history display |
| F219 | P0 | Sensitive field clipboard suppression | Password input attributes | Implemented; system clipboard reads and history surface are suppressed |
| F220 | P0 | Explicit clipboard paste confirmation | Paste action | P0 planned |
| F221 | P0 | Word delete preview | Selection snapshot | P0 planned |
| F222 | P0 | Sentence delete preview | Break iterator | P0 planned |
| F223 | P0 | Cursor left/right action | InputConnection | P1 planned |
| F224 | P0 | Select-all action | InputConnection | Implemented in existing keyboard quick actions |
| F225 | P0 | Selection end expansion | Selection snapshot | P1 planned |
| F226 | P0 | Selection start contraction | Selection snapshot | P1 planned |
| F227 | P0 | Caps-lock reset on field change | Editor lifecycle | Implemented; user can opt to remember caps-lock state |
| F228 | P0 | Keyboard field-type reset | Editor lifecycle | Implemented |
| F229 | P0 | Reduced-motion key feedback | Accessibility settings | P1 planned |
| F230 | P0 | Haptic feedback opt-in | Haptic API | Implemented in existing input-feedback settings |
| F231 | P0 | Long-press delay setting | Gesture controller | P1 planned |
| F232 | P0 | Gesture sensitivity reset | Preference store | P1 planned |
| F233 | P0 | Accent popup edge clamping | Popup layout | P0 planned |
| F234 | P0 | Long-press popup scroll safety | Popup layout | P1 planned |
| F235 | P0 | Physical keyboard shortcut map | Android key events | P1 planned |
| F236 | P0 | TalkBack action labels | Compose semantics | P1 planned |
| F237 | P0 | High-contrast theme guard | Theme system | P1 planned |
| F238 | P0 | Large-font layout preview | Compose density | P1 planned |
| F239 | P0 | Right-to-left action mirroring | Layout direction | P0 planned |
| F240 | P0 | Incognito field behavior | Editor input attributes | Implemented for Septante actions and clipboard history |
| F241 | P0 | Account sign-out state | Secure session store | Implemented; remote provider logout is best-effort |
| F242 | P0 | Account sign-in validation | Auth provider | Implemented; live provider not configured |
| F243 | P0 | Account sign-up validation | Auth provider | Implemented; live provider not configured |
| F244 | P0 | HTTPS-only account transport | Auth provider | Implemented |
| F245 | P0 | Android Keystore session token | Android Keystore | Implemented |
| F246 | P0 | Password not persisted | Account repository | Implemented |
| F247 | P0 | Remote logout best-effort | Auth provider | Implemented |
| F248 | P0 | Local logout offline | Secure session store | Implemented |
| F249 | P0 | Account-provider missing-state UI | Build configuration | Implemented |
| F250 | P0 | Keyboard remains usable signed out | IME lifecycle | Implemented; account is optional |
| F251 | P0 | Privacy behavior opt-in | Preference store | Implemented |
| F252 | P0 | Cloud behavior opt-out default | Preference store | Implemented |
| F253 | P0 | Personalization reset | Preference store | Implemented |
| F254 | P0 | No raw text telemetry | Telemetry policy | Implemented; Septante has no content telemetry path |
| F255 | P0 | No raw keystroke telemetry | Telemetry policy | Implemented; Septante has no keystroke telemetry path |
| F256 | P0 | No raw clipboard telemetry | Telemetry policy | Implemented; Septante has no clipboard telemetry path |
| F257 | P0 | No raw audio telemetry | Voice policy | Implemented; voice is handed to Android |
| F258 | P0 | Session-only text preview | Result Window state | Implemented; persistence requires explicit Save |
| F259 | P0 | Sensitive clipboard auto-clean | Clipboard database | Implemented; configurable on Android 13+, disabled by default |
| F260 | P0 | Clipboard pin protects cleanup | Clipboard database | Tested; pinned clips are excluded from sensitive and age-based cleanup |
| F261 | P0 | Clipboard item delete | Clipboard database | Implemented; existing FlorisBoard clipboard history |
| F262 | P0 | Clipboard collection groups | Clipboard database | P1 planned |
| F263 | P0 | Clipboard text-only mode | Clipboard settings | P1 planned |
| F264 | P0 | Clipboard sync opt-in | Clipboard settings | Implemented; explicit read consent is off by default |
| F265 | P0 | System clipboard read opt-in | Android clipboard | Implemented; internal clipboard, consent, and a sync mode are required |
| F266 | P0 | Primary clip clear confirmation | Clipboard manager | P0 planned |
| F267 | P0 | History-size limit setting | Clipboard database | Implemented in existing clipboard settings and manager |
| F268 | P0 | History age cleanup setting | Clipboard database | Implemented in existing clipboard settings and manager |
| F269 | P0 | Incognito history suppression | Incognito state | Implemented; reads are blocked and the history panel is hidden |
| F270 | P0 | Clipboard search | Clipboard database | P1 planned |
| F271 | P0 | Local note draft | Result Window state | P1 planned |
| F272 | P0 | Pinned note | Local database | P1 planned |
| F273 | P0 | Note folder | Local database | P1 planned |
| F274 | P0 | Note title extraction | Local text tools | P1 planned |
| F275 | P0 | Note plain-text export | Android storage | P1 planned |
| F276 | P0 | Note markdown export | Android storage | P1 planned |
| F277 | P0 | Note copy | Android clipboard | P1 planned |
| F278 | P0 | Note insert | Editor commit | P1 planned |
| F279 | P0 | Note replace | Editor range | P1 planned |
| F280 | P0 | Note exact undo | Transaction snapshot | P1 planned |
| F281 | P1 | Text title case | Local transformer | Tested |
| F282 | P1 | Text sentence case | Local transformer | Tested |
| F283 | P1 | Text to bullets | Local transformer | Tested |
| F284 | P1 | Text unwrap | Local transformer | Tested |
| F285 | P1 | Trim whitespace | Local transformer | Tested |
| F286 | P1 | Remove duplicate lines | Local text tools | Tested; stable first occurrence |
| F287 | P1 | Sort lines ascending | Local text tools | Tested; locale-independent ordering |
| F288 | P1 | Sort lines descending | Local text tools | Tested; locale-independent ordering |
| F289 | P1 | Deduplicate words | Local text tools | Tested; case-insensitive, preserves first-seen spelling |
| F290 | P1 | Slug generation | Local text tools | Tested; Unicode normalization and mark removal |
| F291 | P1 | Email address extraction | Local text tools | Tested; deterministic pattern extraction |
| F292 | P1 | URL extraction | Local text tools | Tested; unique HTTP(S) links |
| F293 | P1 | Phone number extraction | Local text tools | Tested; heuristic number pattern, not locale validation |
| F294 | P1 | JSON formatting | Local parser | Tested; parses and pretty-prints JSON |
| F295 | P1 | JSON validation | Local parser | Tested; invalid input fails without output |
| F296 | P1 | XML formatting | Android parser | Tested; local formatter disables DTD/external entity access |
| F297 | P1 | CSV to table preview | Local parser | Tested; quoted fields, escaped quotes, multiline cells and uneven rows |
| F298 | P1 | Table to CSV export | Local formatter | Tested; Markdown table rows and CSV escaping |
| F299 | P1 | Markdown to plain text | Local parser | Tested; common headings/lists/links/images/code markers |
| F300 | P1 | Plain text to Markdown | Local formatter | Tested; paragraph joining plus ATX heading and bullet/numbering normalization; no full Markdown parse |
| F301 | P1 | Markdown table preview | Result Window | Tested; aligned plain-text grid for simple pipe tables; not rendered Markdown and no full spec support |
| F302 | P1 | Code block preview | Result Window | P1 planned |
| F303 | P1 | Diff preview | Local text tools | Tested; line-level LCS preview, capped at 120 lines per side |
| F304 | P1 | Character count | Local text tools | Tested; preview counts Unicode code points |
| F305 | P1 | Word count | Local Unicode tokenizer | Tested; Unicode letters/numbers and combining marks |
| F306 | P1 | Reading-time estimate | Local text tools | Tested; heuristic 200 words/minute |
| F307 | P1 | Line count | Local text tools | Tested; included in Text statistics |
| F308 | P1 | Byte count | Local text tools | Tested; UTF-8 bytes |
| F309 | P1 | Sentence count | Local text tools | Tested; heuristic punctuation segmentation |
| F310 | P1 | Paragraph count | Local text tools | Tested; blank-line segmentation |
| F311 | P1 | Unicode character inspector | Unicode API | Tested; names and code points, capped at 256 entries |
| F312 | P1 | Invisible-character viewer | Unicode API | Tested; escapes format/control characters in preview |
| F313 | P1 | RTL text isolation | Layout direction | Tested; wraps preview in U+2067/U+2069 isolate markers |
| F314 | P1 | Locale-aware capitalization | Locale API | Tested; locale-tagged upper/lower/title preview |
| F315 | P1 | Locale-aware number format | Locale API | Tested; platform locale data; dot-decimal input only |
| F316 | P1 | Locale-aware date format | Locale API | Tested; ISO input formatted with platform locale data |
| F317 | P1 | Locale-aware sort | Locale API | Tested; first line is the locale tag; platform collation |
| F318 | P1 | Bidi text safety preview | Android bidi | Tested; counts and reveals common bidi controls, not a spoofing verdict |
| F319 | P1 | Keyboard language quick switch | Subtype manager | P0 planned |
| F320 | P1 | Language layout preview | Layout manager | P1 planned |
| F321 | P1 | Regional spelling variant | Dictionary provider | P1 planned |
| F322 | P1 | Dictionary lookup | Local/selected provider | P1 planned |
| F323 | P1 | Synonym list | Provider adapter | P2 planned |
| F324 | P1 | Antonym list | Provider adapter | P2 planned |
| F325 | P1 | Pronunciation display | Provider adapter | P2 planned |
| F326 | P1 | Grammar issue preview | Provider adapter | P2 planned |
| F327 | P1 | Rewrite tone preview | Provider adapter | P2 planned |
| F328 | P1 | Summary preview | Provider adapter | P2 planned |
| F329 | P1 | Extract facts | Provider adapter | P2 planned |
| F330 | P1 | Translation result preview | Translation provider | P2 planned |
| F331 | P1 | Translation language swap | Translation provider | P2 planned |
| F332 | P1 | Translation source buffer | Result Window | P1 planned |
| F333 | P1 | Voice partial transcript preview | Voice provider | P2 planned |
| F334 | P1 | Voice transcript correction preview | Voice provider | P2 planned |
| F335 | P1 | Voice explicit insert confirmation | Voice provider | P2 planned |
| F336 | P1 | Voice explicit replacement confirmation | Voice provider | P2 planned |
| F337 | P1 | OCR capture preview | Camera/Storage API | P2 planned |
| F338 | P1 | OCR text preview | ML provider | P2 planned |
| F339 | P1 | OCR insert confirmation | ML provider | P2 planned |
| F340 | P1 | Image text extraction | ML provider | P2 planned |
| F341 | P1 | Photo document scan | CameraX/provider | P2 planned |
| F342 | P1 | PDF text export | Android storage | P2 planned |
| F343 | P1 | Markdown export | Android storage | P1 planned |
| F344 | P1 | Share result | Android share sheet | Implemented; explicit Android share handoff |
| F345 | P1 | Save result | Local storage | Implemented; explicit local save, preview, and delete |
| F346 | P1 | Search result card | Provider adapter | P2 planned |
| F347 | P1 | URL preview card | Network provider | P2 planned |
| F348 | P1 | Tracking parameter removal | Local URL parser | Tested; removes common UTM/ad query parameters and preserves other URL components |
| F349 | P1 | Address format preview | Locale/address tools | Tested; envelope/form layout for US, GB, DE, FR, JP, CA and AU only; no geocoding or address validation |
| F350 | P1 | Date difference preview | Local date parser | Tested; signed ISO date difference in days |
| F351 | P1 | Time zone conversion | Local timezone API | Tested; IANA zones, rejects ambiguous/nonexistent local times |
| F352 | P1 | Currency conversion | Configured provider | P2 planned |
| F353 | P1 | Unit conversion | Local converter | Tested; common length, weight and volume units |
| F354 | P1 | Temperature conversion | Local converter | Tested; Celsius, Fahrenheit and Kelvin |
| F355 | P1 | Length conversion | Local converter | Tested; metric and common imperial units |
| F356 | P1 | Weight conversion | Local converter | Tested; metric, pounds and ounces |
| F357 | P1 | Volume conversion | Local converter | Tested; metric and common US units |
| F358 | P1 | Base conversion | Local converter | Tested; arbitrary radices 2–36 |
| F359 | P1 | Hex to decimal conversion | Local converter | Tested; signed decimal and hexadecimal shorthand |
| F360 | P1 | Percentage change calculation | Expression parser | Tested; positive/negative change from a baseline |
| F361 | P1 | Tax calculation | Expression/parser | Tested; percentage added to an amount, rounded to cents |
| F362 | P1 | Tip calculation | Expression/parser | Tested; percentage and optional even split, rounded to cents |
| F363 | P1 | Loan amortization preview | Local finance calculator | Tested; fixed-rate equal monthly payment, interest and total; no schedule table, taxes, fees or insurance |
| F364 | P1 | Date arithmetic | Local date API | Tested; ISO date plus/minus days, weeks, months or years |
| F365 | P1 | Time duration arithmetic | Local date API | Tested; clock and compact unit durations |
| F366 | P1 | Equation solve preview | Expression/provider | P2 planned |
| F367 | P1 | LaTeX conversion | Expression/provider | P2 planned |
| F368 | P1 | Code format preview | Language/provider | P2 planned |
| F369 | P1 | Code explain preview | Provider adapter | P2 planned |
| F370 | P1 | Code debug preview | Provider adapter | P2 planned |
| F371 | P1 | Developer log formatting | Local text tools | Tested; ISO and logcat line alignment with normalized levels; lines without a detected timestamp fail closed |
| F372 | P1 | JSON log redaction | Local text tools | Tested; listed secret field names only |
| F373 | P1 | Secret-pattern redaction | Local text tools | Tested; fixed pattern list; pattern-only coverage |
| F374 | P1 | HTTP header redaction | Local text tools | Tested; listed header names; headers only |
| F375 | P1 | Stack trace summary | Provider adapter | Tested; static local frame summary only; no provider, deobfuscation or minified-frame resolution |
| F376 | P1 | Shell-command safety preview | Local parser | Tested; fixed pattern list with nothing executed; a clean result does not prove a command is safe |
| F377 | P1 | SQL format preview | Local formatter | Tested; clause-per-line formatting with literals and comments preserved; unbalanced quotes and non-SQL fail closed |
| F378 | P1 | SQL injection warning | Static analyzer | Tested; static pattern scan of pasted text only; no query executed and a clean result is not a guarantee |
| F379 | P1 | Regex test preview | Java regex | Tested; 128-char pattern and 4,096-char subject caps; ambiguous quantifiers rejected |
| F380 | P1 | Regex explanation | Provider adapter | P2 planned |
| F381 | P1 | Cron expression preview | Local parser | Tested; five-field minute schedules; next five local times |
| F382 | P1 | UUID generation | Java UUID | Tested; generated locally on explicit action |
| F383 | P1 | Timestamp conversion | Java time | Tested; explicit epoch seconds/milliseconds or ISO instant to UTC |
| F384 | P1 | Base64 encode/decode | Java Base64 | Tested; UTF-8 input/output, malformed decode fails closed |
| F385 | P1 | URL encode/decode | Java URI | Tested; UTF-8 form encoding |
| F386 | P1 | Hash preview | Java crypto | Tested; local SHA-256 digest preview |
| F387 | P1 | File-size converter | Local converter | Tested; SI and IEC units, no filesystem access |
| F388 | P1 | Color conversion | Local converter | Tested; six-digit hex/RGB to HEX, RGB and HSL |
| F389 | P1 | Hex color preview | Local converter | Tested; luminance and WCAG contrast text preview for six/three-digit hex and rgb(); no color swatch is rendered |
| F390 | P1 | DPI/PPI converter | Local converter | Tested; pixel-density and physical-length forms |
| F391 | P1 | Audio waveform preview | Media provider | P2 planned |
| F392 | P1 | Video caption preview | Media provider | P2 planned |
| F393 | P1 | Image crop preview | Android image APIs | P2 planned |
| F394 | P1 | QR decode preview | ML provider | P2 planned |
| F395 | P1 | QR generate preview | Android graphics | P2 planned |
| F396 | P1 | Barcode decode preview | ML provider | P2 planned |
| F397 | P1 | Contact card formatting | Android contacts | P2 planned |
| F398 | P1 | Calendar text formatting | Android calendar | P2 planned |
| F399 | P1 | Reminder text preview | Android intents | P2 planned |
| F400 | P1 | Map-direction text preview | Android intents | P2 planned |

## Behavior-adaptive additional 50

| ID | Phase | Feature | Dependencies | Verification | Privacy guardrail |
|---|---|---|---|---|---|
| B401 | P1 | Frequently used local action ranking | Opt-in derived counters | Implemented; limited to three fixed Dock actions | Minimal on-device counters |
| B402 | P1 | Contextual action recommendation slot | Opt-in context classifier | P1 planned | No pinned movement |
| B403 | P1 | Dock density adaptation | Screen size/accessibility settings | P1 planned | User override persists |
| B404 | P1 | Recent action unpinned slot | Opt-in action history | P1 planned | Inspectable/resettable |
| B405 | P1 | Hide unused Dock items | Opt-in action usage | P1 planned | Never hide pinned |
| B406 | P1 | Restore default Dock | Preference store | P1 planned | Immediate reset |
| B407 | P1 | Suggestion timing preference | Local timing metrics | P1 planned | No content logging |
| B408 | P1 | Lowercase-default field learning | Opt-in field category | P1 planned | No app text sent |
| B409 | P1 | Punctuation cadence adaptation | Opt-in local cadence | P1 planned | No keystroke logging |
| B410 | P1 | Auto-space preference adaptation | Opt-in local result | P1 planned | Reversible |
| B411 | P1 | Haptic intensity adaptation | Accessibility feedback settings | P1 planned | Opt-in |
| B412 | P1 | Popup delay adaptation | Gesture metrics | P1 planned | Resettable |
| B413 | P1 | Long-press safe-region adaptation | Screen metrics | P1 planned | No text use |
| B414 | P1 | One-handed layout recommendation | Screen-size metrics | P1 planned | User approval |
| B415 | P1 | Keyboard height recommendation | Device metrics | P1 planned | User approval |
| B416 | P1 | Split-keyboard recommendation | Device metrics | P1 planned | User approval |
| B417 | P1 | Language switch recommendation | Opt-in subtype usage | P1 planned | No content logging |
| B418 | P1 | Emoji cadence recommendation | Opt-in emoji usage | P1 planned | Local-only |
| B419 | P1 | Clipboard result ranking | Opt-in clipboard categories | P1 planned | No clipboard bodies logged |
| B420 | P1 | Recent result reuse | Opt-in local metadata | P1 planned | Inspectable |
| B421 | P1 | Workflow sequence suggestions | Opt-in local action sequence | P1 planned | Requires approval |
| B422 | P1 | Repeated transform shortcut | Opt-in local operation counter | P1 planned | Never auto-run |
| B423 | P1 | Writing style suggestion | Opt-in local style category | P2 planned | No cloud by default |
| B424 | P1 | Field category recognition | Local input attributes | P1 planned | No raw text |
| B425 | P1 | Email-writing quick actions | Field category | P1 planned | Preview-only |
| B426 | P1 | Code-field quick actions | Local field category | P1 planned | Preview-only |
| B427 | P1 | Numeric-field quick actions | Field input type | P1 planned | Preview-only |
| B428 | P1 | Password-field action suppression | Password field attributes | Implemented; Septante and clipboard history | Mandatory |
| B429 | P1 | Incognito-field action suppression | Incognito attributes | Implemented; Septante and clipboard history | Mandatory |
| B430 | P1 | Accessibility mode recommendation | Local accessibility settings | P1 planned | User approval |
| B431 | P1 | TalkBack workflow simplification | TalkBack state | P1 planned | No input text |
| B432 | P1 | Large-text preview scaling | System font scale | P1 planned | User approval |
| B433 | P1 | Reduced-motion adaptation | System animation preference | P1 planned | Automatic system respect |
| B434 | P1 | High-contrast adaptation | System contrast setting | P1 planned | Automatic system respect |
| B435 | P1 | Break-timer reminders | Local session metrics | P2 planned | Opt-in only |
| B436 | P1 | Typing fatigue recommendation | Local session duration | P2 planned | No keystroke logging |
| B437 | P1 | One-handed fatigue recommendation | Device orientation/size | P2 planned | User approval |
| B438 | P1 | Session duration summary | Minimal local metrics | P2 planned | Inspectable/resettable |
| B439 | P1 | Result-window size memory | Opt-in UI metrics | P1 planned | Local-only |
| B440 | P1 | Dock position memory | Opt-in UI metrics | P1 planned | Pinned controls unchanged |
| B441 | P1 | Local personalized vocabulary | Opt-in local dictionary | P1 planned | Export/delete |
| B442 | P1 | Personal vocabulary reset | Local dictionary | P1 planned | Immediate reset |
| B443 | P1 | Misspelling pattern reduction | Opt-in local aggregate | P2 planned | No raw text |
| B444 | P1 | Suggestion confidence calibration | Local aggregate feedback | P2 planned | No cloud profiling |
| B445 | P1 | Privacy dashboard | Preference/repository state | Implemented; local counters are inspectable and resettable | Inspectable |
| B446 | P1 | Data export | Local derived data | P1 planned | Explicit export |
| B447 | P1 | Data deletion | Local derived data | P1 planned | Immediate |
| B448 | P1 | Consent revocation | Preference repository | Implemented; disabling personalization stops future counters | Stops future collection |
| B449 | P1 | Cloud profiling hard lock | Privacy preferences | Blocked; no cloud-profile feature or service exists | Mandatory default off |
| B450 | P1 | Raw-text collection hard lock | Repository policy | Implemented; Septante has no raw-content collection path | Mandatory never |
