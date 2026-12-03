# Integrating `:ai` into FlorisBoard (`septante-os`)

Once `https://github.com/lukecamille8-ctrl/septante-os.git` (`main`) is cloned locally:

## 1. Copy files into `septante-os`
- Copy `ai/` → `<septante-os>/ai/`
- Copy `ARCHITECTURE.md` → `<septante-os>/ARCHITECTURE.md`
- Copy `integration/FlorisTextContextBridge.kt` → `<septante-os>/app/src/main/kotlin/dev/septante/ai/android/FlorisTextContextBridge.kt`
- Copy `integration/SeptanteAiSmartbar.kt` → `<septante-os>/app/src/main/kotlin/dev/septante/ai/ui/SeptanteAiSmartbar.kt`

## 2. Wire Gradle
In `settings.gradle.kts`:
```kotlin
include(":ai")
```

In `app/build.gradle.kts` (`dependencies` block):
```kotlin
implementation(project(":ai"))
```

Verify the module compiles and passes unit tests:
```bash
./gradlew :ai:test
```

## 3. Wire into `FlorisImeService` & Smartbar
Inside `FlorisImeService`:
```kotlin
private val aiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private val aiController by lazy {
    val router = AiRouter(
        cloudProvider = GeminiCloudProvider(apiKeyProvider = { /* read from Prefs */ null }),
        onDeviceProvider = OnDeviceProvider(engine = null),
    )
    val bridge = FlorisTextContextBridge(
        inputConnectionProvider = { currentInputConnection },
        editorInfoProvider = { currentInputEditorInfo },
    )
    AiController(router = router, bridge = bridge, scope = aiScope)
}
```
And render `SeptanteAiSmartbar(controller = aiController, onVoiceClick = { /* launch voice dictation */ })` in FlorisBoard's Smartbar Compose slot.
