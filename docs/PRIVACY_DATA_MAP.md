# Septante privacy data map

This foundation performs transformations entirely inside the keyboard process.

- Source text for the Result Window: read from the existing editor snapshot or the
  current word/selection. It is held in process memory only.
- Transformation output: held in process memory; no network calls or persistence.
- Word/character analysis: computed locally from the current preview only; not
  persisted or sent over the network. The operation limit is 32,768 UTF-16 code
  units; displayed character counts use Unicode code points.
- Local text tools: line/word processing, extraction, JSON formatting, Markdown
  conversion, URL cleanup, encoding, hashing and UUID generation run in-process
  on the current preview. Results stay in the Result Window until an explicit
  copy/save/insert/replace/share action.
- Local converters and estimates: values are parsed and computed on-device from
  the current preview. No conversion input or result is transmitted or stored
  unless the user explicitly applies/saves/shares the preview.
- Date/time utilities: ISO dates, timestamps and named time zones are processed
  locally. No device location, calendar, or network time service is accessed.
- File-size and color converters: only the text entered in the Result Window is
  parsed locally; no filesystem, image, or device-color data is read. The color
  preview's luminance and contrast numbers are computed on-device from that
  parsed value.
- Developer and markup previews (SQL and log formatting, stack trace summary,
  shell/SQL injection scans, address layout, plain text to Markdown and table
  preview): operate only on the pasted preview text, entirely on-device. The
  scans execute no commands and no queries, and nothing is transmitted.
- CSV/table conversion: parsing and formatting operate only on the current text
  preview and remain local until the user applies, saves, or shares the result.
- XML formatting: parses only the current preview on-device; DTD and external
  entity access are disabled, and unsupported secure parser settings fail closed.
- Unicode inspection: code-point names and invisible/control markers are
  generated locally from the selected preview, capped to 256 displayed code
  points, and are not persisted.
- Local preview tools (locale formatting, duration arithmetic, line diff,
  redaction, regex testing, cron preview and DPI conversion): operate only on
  the current preview text, entirely on-device. Outputs stay in the Result
  Window until an explicit Insert, Replace, Save or Share and are not persisted;
  redaction never transmits the pasted content.
- Saved result: stored in app-private local preferences only after the user taps Save;
  not synced to an account. The keyboard shelf supports previewing, deleting one
  item, or clearing all saved results. At most 20 results (32,768 UTF-16 code units each)
  are retained.
- Clipboard copy: uses Android clipboard only after explicit user action.
- System clipboard import: handled by the existing FlorisBoard clipboard feature only
  when internal clipboard mode is enabled and after a separate explicit setting is
  enabled (off by default). Import is blocked in incognito and password fields.
  Existing history is hidden in those fields but is retained until the user deletes
  it; history retention has its own setting. Android-marked sensitive clips are
  displayed redacted and can be auto-cleaned; pinned clips are excluded from
  automatic sensitive/age-based expiry.
- Insert/Replace: writes to the current host field only after explicit user action.
- Undo: replaces the latest Septante output with the exact captured original text.
- Behavior-informed suggestions: when explicitly enabled, local preferences store
  action identifiers and counts only. No raw text, keystrokes, clipboard contents,
  prompts, or audio are used for personalization.
- Sensitive input: Septante surfaces are hidden in incognito and password fields.

Septante does not log source text, keystrokes, prompts or result text.
