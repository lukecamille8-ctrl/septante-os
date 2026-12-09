# Platform limitations

- Target platform: Android 8.0+ (`minSdk 26`), as configured by the existing app.
- iOS is not implemented in this repository. There are no iOS app/keyboard targets
  or shared Kotlin Multiplatform module; see `PLATFORM_SUPPORT.md` for the verified
  matrix and native-extension constraints.
- The build requires a local Android SDK, NDK, and the repository-pinned CMake
  4.0.2. The SDK used for verification lacks that CMake package, so the complete
  native APK assemble could not finish; Kotlin compilation and unit tests did run.
- The Septante Result Window is embedded in the IME surface. It is not a separate
  system overlay.
- Text transformation is local and deterministic. No text leaves the device.
- Local Septante text operations are limited to 32,768 UTF-16 code units per
  request/input/output. Word counts use Unicode letters/numbers; character counts
  count Unicode code points, not user-perceived grapheme clusters.
- Text statistics use heuristic sentence boundaries; phone extraction is a
  pattern-based candidate finder, not locale-aware phone validation. Markdown
  conversion supports common inline syntax only, and URL tracking cleanup removes
  known query keys without determining whether a destination is safe.
- Unit conversion accepts a single value and a supported unit pair; temperature
  uses standard Celsius/Fahrenheit/Kelvin formulas. Tax/tip outputs are generic
  amounts rounded to cents with no currency/locale selection, and reading time is
  an estimate based on 200 words per minute.
- Date/time tools accept ISO date/time input and IANA time-zone IDs; ambiguous or
  nonexistent local wall times are rejected. Date arithmetic uses the platform's
  ISO/Gregorian `java.time` behavior, and timestamps require an explicit Unix unit
  or ISO instant.
- File-size conversion uses SI/IEC byte units entered as text, not actual file
  metadata. Color conversion accepts six-digit hex, three-digit hex or
  `rgb(...)`; it reports HSL values as text and does not render a swatch or
  support alpha. The color preview computes WCAG relative luminance and
  contrast ratios as text from the parsed value only; it shows no rendered
  color and does not judge any real UI context.
- Loan amortization accepts one fixed-rate principal, annual percentage rate
  and term in months, and returns the equal monthly payment, total interest and
  total paid (zero rate supported). It has no amortization schedule table,
  compounding options, taxes, fees, insurance or currency/locale selection.
- Address formatting accepts explicit `country`/`name`/`street`/`locality`/
  `region`/`postal` key/value lines and supports only US, GB, DE, FR, JP, CA
  and AU layouts. It does not geocode, validate or look up postal codes, and
  unknown countries or malformed input fail closed.
- Plain text to Markdown joins wrapped paragraphs and normalizes ATX headings,
  bullets and numbering only; Markdown table preview renders an aligned
  plain-text grid for simple pipe tables. Neither is a full Markdown parser or
  a rendered Markdown view, and both reject input that does not match.
- SQL formatting splits statements and places major clauses on new lines while
  preserving string literals and comments, but it is not a full SQL parser and
  rejects unbalanced quotes or text without SQL keywords. Log formatting
  requires a detected ISO or logcat timestamp per line and normalizes level
  names; stack trace summarizing is static text analysis that does not
  deobfuscate, symbolicate or resolve minified frames. Shell safety and SQL
  injection scans are fixed pattern lists over pasted text that execute
  nothing: a clean result proves nothing about real safety, unlisted patterns
  are missed, and only the listed shapes are reported.
- CSV conversion supports strict comma-separated fields, double-quoted values
  and doubled quote escapes; Markdown conversion handles simple pipe tables and
  does not implement the full Markdown specification.
- XML formatting requires a platform parser that supports all configured secure
  processing controls; if those controls are unavailable, formatting is rejected
  rather than falling back to external-entity processing.
- Unicode inspection displays at most 256 code points and identifies common
  formatting/bidi controls; it is not a comprehensive Unicode spoofing detector
  or a substitute for reviewing the original text.
- Locale-aware case, number, date and sort previews require an explicit
  well-formed locale tag, use platform locale and collation data, and do not
  parse locale-formatted numbers as input; unassigned but well-formed tags fall
  back to platform defaults. They are not translation or dictionary services.
- Duration arithmetic accepts clock (`H:MM:SS`) and compact (`2h30m`) duration
  units only, without dates or time zones. Line diff is a bounded line-level LCS
  (120 lines per side), not a word, formatting or document diff.
- Redaction uses fixed pattern, JSON field-name and HTTP header-name lists; it
  can miss unlisted secrets, inspects no HTTP bodies, and makes no safety
  guarantee about the remaining text.
- Regex preview compiles Java regexes with a 128-character pattern cap and a
  4,096-character subject cap, and rejects nested or alternation quantifier
  patterns as ambiguous; it is a preview, not a sandbox, and very unusual
  patterns can still be slow.
- Cron preview supports five-field minute schedules only (no seconds, names,
  time zones or `@` aliases), returns the next five occurrences within 366 days,
  and treats either day field as matching when both day fields are restricted.
- DPI/PPI conversion is arithmetic on values entered as text; it does not probe
  device hardware or inspect images.
- Insert and Replace depend on the host editor's `InputConnection` support. Raw or
  unconventional input editors may not expose a valid selection or reliable cursor
  state.
- System clipboard import belongs to FlorisBoard's existing clipboard feature, not
  Septante's Result Window. It requires internal clipboard mode plus explicit
  consent (off by default), is suppressed in incognito/password fields, and is
  subject to OS foreground/IME restrictions.
- The local calculator supports decimal arithmetic, parentheses, powers, roots,
  trigonometric/logarithmic functions, absolute value, percentage-of and percentage
  change operations, and `pi`/`e`; it is not a
  symbolic algebra, graphing, or arbitrary-precision scientific engine.
- Account sign-in/sign-up requires a build-configured HTTPS provider base URL.
  No provider, credentials or backend endpoints exist in this repository.
- The provider adapter expects `POST /auth/signup` and `POST /auth/login` with JSON
  `{ "email": "...", "password": "..." }`, a JSON `accessToken` response, and
  `POST /auth/logout` with a Bearer token. Connect it only to a compatible service.
- The secure account adapter stores only provider-issued opaque session ciphertext
  in Android Keystore and never persists passwords.
- Web search uses an explicit Google browser handoff.
- Maps and music use explicit Android external intents; Septante cannot guarantee a
  destination app is installed or can play a result.
- Calendar uses Android's explicit event insertion intent; no calendar data is read.
- Image generation is unavailable until a real configured provider exists.
- GIF search and sticker insertion are unavailable without an actual provider and
  compatible host-app content commit support. Emoji remain available offline.
- The voice key hands off to the currently configured Android voice input method;
  results, permissions, availability and processing policy are owned by that app.
- The Result Window is not an unrestricted phone automation surface. It uses explicit
  Android intents for selected web, Maps, music and Calendar actions only.
