# Septante for iOS (SwiftUI Keyboard Extension + KMP `SeptanteAiKit`)

## 1. Build the Shared KMP XCFramework (on macOS)
```bash
./gradlew :ai:assembleSeptanteAiKitXCFramework
```
*(Or link `ai/build/bin/iosArm64/releaseFramework/SeptanteAiKit.framework` in Xcode.)*

## 2. Xcode Project Setup
1. Create a new **iOS App** target (`SeptanteHostApp`) in Xcode.
2. Add a **Custom Keyboard Extension** target (`SeptanteKeyboard`).
3. Set `NSExtensionPrincipalClass` in `SeptanteKeyboard/Info.plist` to `$(PRODUCT_MODULE_NAME).SeptanteKeyboardViewController`, and set `RequestsOpenAccess` to `YES` (required for Gemini API network calls and Keychain/App Group sharing).
4. Add `IosTextContextBridge.swift`, `SeptanteKeyboardView.swift`, and `SeptanteKeyboardViewController.swift` to the `SeptanteKeyboard` target.
5. Link `SeptanteAiKit.xcframework` to `SeptanteKeyboard` and replace the stub in `handleAiTask` with `AiRouter.execute(...)`.
