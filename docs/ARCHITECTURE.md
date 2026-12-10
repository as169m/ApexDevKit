# Apex DevKit — System Architecture & Technical Blueprint

## 1. System Architecture
Apex DevKit follows **Clean Architecture + MVVM** with UI-independent native processing engines:

- **UI Layer (`com.example.devkit.ui`)**: Jetpack Compose Material 3 screens, 15 developer themes (`DevKitThemes`), adaptive `NavigationBar` / `NavigationRail`, universal `CommandPaletteDialog`, and `DevKitViewModel`.
- **Core Layer (`com.example.devkit.core`)**:
  - `sdk/` — Apex Core SDK compatibility adapters (`ApexCoreRegistry`, `ApexEventBus`, `ApexSecretRedactor`, `ApexDeviceInspector`)
  - `security/` — Android Keystore AES-256-GCM `SecureVaultManager` (`noBackupFilesDir`, zero plaintext secrets in Room)
  - `registry/` — Central declarative `ToolRegistry`
  - `database/` — Room SQLite (`DevKitDatabase`: snippets, tool history, favorites, projects, saved API requests, scratchpads)
  - `datastore/` — Jetpack DataStore Preferences (`DevKitPreferences`)
- **Engine Layer (`com.example.devkit.engine`)**: Pure Kotlin, UI-free, unit-testable engines (`JsonProcessingEngine`, `EncodingEngine`, `JwtEngine`, `RegexEngine`, `CryptographyEngine`, `TimestampNumberEngine`, `TextProcessingEngine`, `ColorDesignEngine`, `ApiRequestEngine`, `NetworkDiagnosticsEngine`, `ProjectDetectorEngine`, `SyntaxHighlighter`, `ConsoleCommandEngine`).

## 2. Apex Core SDK Assessment
- **Bundled SDK Status**: No pre-built Apex Core SDK artifact exists in this standalone workspace.
- **Compatibility Adapters Active**: `apex-core-common`, `apex-core-designsystem`, `apex-core-security`, `apex-core-database`, `apex-core-networking`, `apex-core-eventbus`.
- **Planned / Deferred**: `apex-core-ipc` (requires installed sibling Apex apps) and `apex-core-ai` (optional user-configured provider).

## 3. Room SQLite Entity-Relationship Summary
- `snippets` (indexed on `language`, `isFavorite`) — Parameterized `{{var}}` code snippets
- `tool_history` (indexed on `toolId`, `executedAtMs`) — Sanitized, secret-redacted execution history
- `tool_favorites` — Pinned dashboard tool IDs and sort order
- `projects` (indexed on `updatedAtMs`) — SAF project workspaces & detected manifests
- `api_requests` (indexed on `collectionName`, `updatedAtMs`) — Saved REST requests (secret refs only, never raw tokens)
- `scratchpads` (indexed on `updatedAtMs`) — Multi-tab local code/JSON scratchpads

## 4. Library Evaluations & Roadmap Selections
| Capability | Current / Planned Choice | Status & Notes |
|---|---|---|
| HTTP & TLS | OkHttp 4.10 | Active · Verified TLS enforced, 2 MB response cap |
| Local DB | Room 2.7 + KSP | Active · Offline-first reactive Flows |
| Preferences | DataStore 1.1 | Active · Theme, profile, editor prefs |
| Code Editor | Compose + `SyntaxHighlighter` (Phase 1), `sora-editor` (Phase 3) | Active baseline + Phase 3 upgrade path |
| SSH / SFTP | SSHJ / Apache MINA SSHD (Phase 4) | Planned · Requires strict host-key verification |
| Terminal PTY | Termux `terminal-emulator` (Phase 4) | Planned · Current Mode A console uses registered handlers |
| Git | Eclipse JGit (Phase 6) | Planned · Pure JVM Android-compatible |

## 5. Security Threat Model & Mitigations
1. **Credential Exposure**: `SecureVaultManager` encrypts secrets with Android Keystore AES-256-GCM in `noBackupFilesDir`. `ApexSecretRedactor` strips Bearer tokens, JWTs, API keys, and passwords from logs/history.
2. **Untrusted Web Playground**: `WebPlaygroundScreen` disables `allowFileAccess`, `allowContentAccess`, `domStorageEnabled`, JS bridges, and blocks outbound HTTP/HTTPS requests unless explicitly toggled on.
3. **ReDoS (Catastrophic Backtracking)**: `RegexEngine` wraps inputs in `BoundedTimeoutCharSequence` with a 500 ms deadline guard.
4. **JWT Algorithm Downgrade**: `JwtEngine` explicitly rejects `alg=none` and uses constant-time `MessageDigest.isEqual` for HMAC verification.
5. **Oversized Payloads**: `JsonProcessingEngine` and `ApiRequestEngine` enforce strict 2 MB payload limits.
6. **Project `.env` Protection**: `ProjectDetectorEngine` reads only safe manifests (`package.json`, `composer.json`) and never reads `.env` files or auto-executes scripts.
7. **Network Security**: `android:usesCleartextTraffic="false"`, default system TLS trust store, and SNI hostname verification in `NetworkDiagnosticsEngine`.

## 6. Code Execution Capability Matrix
- **Mode A (Active)**: Native offline utilities & verified diagnostics (`ConsoleCommandEngine`, all local engines).
- **Mode B (Active)**: Hardened isolated WebView sandbox (`WebPlaygroundScreen`).
- **Mode C (Phase 4)**: Authorized remote SSH execution with host-key verification.
- **Mode D/E (Phase 9)**: Optional external runtime / self-hosted isolated runner.
