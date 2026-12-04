# Septante keyboard coverage audit

The existing FlorisBoard IME remains the foundation. The Septante additions sit above it
and do not replace its key layouts or normal input connection.

| Surface | Current coverage | Source / limitation |
|---|---|---|
| Core character entry | Implemented | Existing text layouts and `InputConnection` pipeline |
| Number and symbol layouts | Implemented | Existing keyboard mode/key data |
| Language switching | Implemented | Existing subtype/globe and layout switching |
| Autocorrect/suggestions | Implemented where configured | Existing NLP/smartbar; provider and language coverage varies |
| Cursor and selection controls | Implemented | Existing editor and keyboard actions |
| Emoji | Implemented offline | Existing local emoji palette and history |
| Voice | Device handoff | Existing voice-input key switches to Android's configured voice IME; Septante does not record audio |
| GIFs | Not available | No provider or GIF search API is configured |
| Stickers | Not available | No provider/insertion integration is configured |
| Settings/customization | Implemented | Existing localization, theme, keyboard, smartbar, typing, gesture, clipboard and media settings |
| Septante action hub | Implemented | Optional scrollable action row and embedded Result Window |
| Account access | Implemented | Account screen is reachable from settings and from the keyboard Dock; sign-out is available in the Dock |
| Clipboard privacy | Implemented | System clipboard reads require internal clipboard mode and explicit opt-in (off by default); history is unavailable in incognito/password fields |
| Return to typing | Implemented | Existing ABC/media toggle, dismiss action, normal keyboard kept underneath |

GIFs and stickers require a real provider and compatible target-app content insertion. Septante
does not claim those features until a provider is integrated and verified. Android IMEs cannot
read arbitrary host-app screen content, control arbitrary apps, or guarantee external intents
will be handled.

Core key positions and ordinary typing remain managed by the existing keyboard. The Septante
action row is a separate optional row; the opt-in suggestion is appended after the fixed actions
and never reorders or hides them.

The full master-spec checkbox audit is in `MASTER_SPEC_TRACEABILITY.md`. This is an Android-only
implementation; the matrix does not imply iOS parity or verified compatibility with every host app.
