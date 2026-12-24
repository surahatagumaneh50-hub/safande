# SONINKE TEXT by SG Group

Native Android multilingual writing studio, offline document manager, and system-wide Android Input Method Editor (`InputMethodService`).

## Supported Languages
- **Soninke** (`snk`) — configurable special-character keys including `ŋ`, `Ŋ`, `ɲ`, `Ɲ`, `ñ`, `Ñ` and accented vowels.
- **English** (`en`)
- **French** (`fr`) — AZERTY layout with diacritics
- **Spanish** (`es`) — QWERTY with `ñ` and inverted punctuation
- **Arabic** (`ar`) — Full RTL layout, Arabic typography (`Noto Sans Arabic`), and mixed BiDi rendering

## Architecture & Packages
All source files live under `app/src/main/java/com/example/`:
- `database/` — Room database (`SoninkeDatabase`), `FolderEntity`, `DocumentEntity`, `FolderDao`, `DocumentDao`
- `data/` — Unicode-safe `RichTextCodec` (bold/italic/underline span persistence) & `DocumentBackupSerializer`
- `models/` — Languages, formats, alignment, sorting, theme enums, storage stats
- `repository/` — `DocumentRepository` with safe transactions
- `settings/` — `SettingsRepository` backed by Jetpack DataStore Preferences
- `editor/` — `EditorViewModel` with undo/redo, rich formatting, list insertion, debounced auto-save
- `keyboard/` — `SoninkeKeyboardService` (`InputMethodService`), `KeyboardLayouts`, `KeyboardViewBuilder`, `KeyboardStatusHelper`
- `export/` — `DocumentExporter` for UTF-8 TXT, Unicode/RTL multi-page PDF (`PdfDocument` + `StaticLayout`), Share sheet (`FileProvider`), and Print (`PrintDocumentAdapter`)
- `navigation/` — Adaptive Navigation Compose (`NavigationBar` on compact, `NavigationRail` on wide screens)
- `ui/` — SG Group Light & Dark Material 3 theme, Home dashboard, Documents/Folders/Recycle Bin, Writing Studio, Keyboard Setup Studio, Settings

## Enabling Soninke Keyboard
1. Build and install the APK.
2. Open **Soninke Text → Keyboard** tab.
3. Tap **Enable Keyboard** and enable **Soninke Keyboard** in Android System Settings.
4. Return to the app and tap **Select Keyboard**, then choose **Soninke Keyboard**.
5. Use it system-wide in WhatsApp, Telegram, browsers, and any Android app.

## Orthography Note
Default Soninke special characters (`ŋ, Ŋ, ɲ, Ɲ, ñ, Ñ, é, è, ë, à, ó, ú, í`) are fully configurable inside the **Keyboard** tab and stored in DataStore so the exact target orthography can be verified and customized before public release.

## Privacy & Security
- 100% offline-first; no account required.
- Zero advertising or analytics SDKs.
- No keystroke logging or network transmission.
- Documents leave the device only when explicitly exported, backed up, printed, or shared.

## Build & Test
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
