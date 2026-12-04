# Septante foundation architecture

Septante is implemented as an in-IME foundation on top of FlorisBoard. The existing Compose
keyboard remains the authority for text entry, input connections, layouts, themes and
host-field lifecycle handling.

## Runtime flow

`TextInputLayout` renders the existing suggestion/candidate smartbar, the Septante Result
Window and the Septante Dock, then the normal text keyboard. Septante operations use the existing
`EditorInstance` and `InputConnection` APIs; they do not scrape the screen or require an
accessibility service.

## P0 foundation

- Septante Dock: open, calculate, uppercase and lowercase actions.
- Septante Result Window: source preview, local transformation preview, insert, replace,
  copy and undo.
- Deterministic calculator: native Kotlin parser supporting precedence and parentheses.
- Exact-range replacement: reversible host-text replacement using Android
  `InputConnection.setSelection` and `commitText`.

Cloud services, voice recognition, translation providers, marketplace Skills and
screen/context automation are not enabled by this slice.
