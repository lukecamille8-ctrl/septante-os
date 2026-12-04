# Septante platform support

## Verified support matrix

| Platform surface | Repository implementation | Build/test evidence | Current status |
|---|---|---|---|
| Android IME and companion settings app | Existing Android/Jetpack Compose app, extended with Septante Dock, Result Window, local actions, account/privacy screens | Septante unit tests pass; app Kotlin compilation succeeds | Implemented foundation; no emulator/device UI verification |
| iOS companion app | No Swift, SwiftUI, UIKit, Xcode project, or iOS target exists | No iOS target or Apple build tool is available in this repository/work environment | Not implemented; cannot be built or validated here |
| iOS custom keyboard extension | No `UIInputViewController`, extension target, or `Info.plist` exists | No Xcode project, `xcodebuild`, or Apple SDK is available | Not implemented; requires a native iOS extension and macOS/Xcode validation |
| Shared cross-platform domain module | No Kotlin Multiplatform/iOS target exists; current calculator/text transformations are pure Kotlin but live in the Android app module and use JVM APIs | Android JVM unit tests only | Candidate for extraction; not yet shared with iOS |

This checkout therefore **does not currently support iOS**. Passing Android checks
does not imply that an iOS app or keyboard builds, installs, or works.

The complete 197-item master checklist was individually classified in
`MASTER_SPEC_TRACEABILITY.md`; `Partial` and `Planned` entries must not be read as
implemented platform support.

## Native iOS implementation roadmap

1. Define the iOS companion app and custom keyboard extension as separate native
   targets, with the extension using `UIInputViewController` and the companion app
   owning setup, account, privacy, and configuration screens.
2. Keep the extension's typing path independent of network services. Add a visible,
   reliable next-keyboard control and adapt layouts to the host's keyboard traits.
3. Establish a small domain boundary for text transformations, calculator
   expressions, action metadata, and privacy preferences. Port or extract those
   behaviors only after agreeing on common data types and numeric semantics; do not
   make the current Android `InputConnection`/Compose UI pretend to be portable.
4. Implement iOS-specific host editing through `UITextDocumentProxy`, then add
   simulator/device tests for insertion, deletion, selection limitations, extension
   switching, secure fields, and host apps that reject third-party keyboards.
5. Add iOS signing, extension provisioning, App Store packaging, and CI on macOS
   with Xcode before advertising iOS availability.

## Apple keyboard constraints to design around

- Secure text fields and phone-pad/name-phone-pad fields use Apple's system keyboard
  instead of a custom keyboard. Individual apps may also reject third-party keyboards.
- A custom keyboard edits through `UITextDocumentProxy`; it is not an unrestricted
  view into the host app. It cannot inspect arbitrary screen contents or rely on
  arbitrary host text access.
- The extension must provide a system keyboard-switching control and adapt to the
  host's requested keyboard type and available dimensions.
- Network access and a shared container with the containing app require the
  `RequestsOpenAccess` capability. Septante must keep ordinary typing usable without
  those capabilities and clearly disclose any feature that needs broader access.
- Apple documents dictation and microphone access as unavailable to custom keyboard
  extensions. Voice input should hand off to supported system/app functionality,
  not claim that the extension records audio.
- The containing app is the appropriate home for onboarding, account management,
  permissions/disclosures, and settings that do not fit the keyboard extension.

## Evidence

- [Apple: Configuring a custom keyboard interface](https://developer.apple.com/documentation/uikit/configuring-a-custom-keyboard-interface)
- [Apple: Custom Keyboard (Extensibility Programming Guide archive)](https://developer.apple.com/library/archive/documentation/General/Conceptual/ExtensibilityPG/CustomKeyboard.html)
