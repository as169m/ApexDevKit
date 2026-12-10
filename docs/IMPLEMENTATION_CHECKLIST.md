# Apex DevKit — Persistent Implementation Checklist

## Phase 0 — Architecture & Foundation
- [x] Inspect workspace & create Apex Core SDK compatibility adapters (`ApexCoreAdapters.kt`)
- [x] Establish central declarative `ToolRegistry` (`ToolRegistry.kt`)
- [x] Implement Android Keystore AES-256-GCM `SecureVaultManager` (`SecureVaultManager.kt`)
- [x] Build 15 professional developer themes with Apex Cyber Blue default (`DevKitThemes.kt`)
- [x] Bundle local `Inter` & `JetBrains Mono` typography (`Type.kt`)
- [x] Create Room SQLite schema, DAOs & Repository (`DevKitDatabase.kt`, `DevKitRepository.kt`)
- [x] Create Jetpack DataStore user preferences (`DevKitPreferences.kt`)
- [x] Generate custom adaptive launcher icon & multi-density PNGs
- [x] Write Architecture & Threat Model documentation (`/docs/ARCHITECTURE.md`)

## Phase 1 — Offline Developer Toolbox & Core Workstation
- [x] First-launch offline onboarding (Profile, live 15-theme picker, favorite tools)
- [x] Customizable Developer Dashboard + Command Palette (`Ctrl+Shift+P` style)
- [x] Adaptive Bottom Navigation (`Home`, `Projects`, `Tools`, `Console`, `Settings`) + Tablet `NavigationRail`
- [x] JSON Developer Studio (Format, Minify, Sort, Flatten, Tree, Path Query, Kotlin/TS/YAML/CSV/SQL)
- [x] Encoding & Decoding Studio (Base64, Base64URL, URL, HTML, Unicode, Hex, Binary, JSON Escape, UTF-8)
- [x] JWT Debugger & Verifier (Decode, Claims/Expiry, HS256/384/512 verify, `alg=none` rejection, Test Mint)
- [x] Regular Expression Lab (Live highlight, groups, replace, flags, 500ms ReDoS guard, pattern library)
- [x] Hashing & Cryptography Studio (SHA-256/384/512, Legacy MD5/SHA-1, HMAC, Password/UUID/ULID/API Key, AES-256-GCM)
- [x] Timestamp, Cron & Number Studio (Unix/ISO/IST, 5-field Cron next-5, Base & Byte converter)
- [x] Text Studio & Unified LCS Diff
- [x] Color & CSS Studio (HEX/RGB/HSL, WCAG 2.1 AA/AAA Contrast, Palette, CSS output)
- [x] Parameterized Code Snippet Manager (Room CRUD + `{{variable}}` live rendering)
- [x] Secure Credential Vault UI (Android Keystore AES-256-GCM)
- [x] Multi-Tab Code Scratchpad Editor + SAF Project Workspace Detector
- [x] Mode A Native DevKit Console + Risk-Classified Server Command Library
- [x] Real OkHttp REST API Client + Code Generator (secret redaction) + Saved Requests
- [x] Real Network & TLS X.509 Certificate Inspector + Offline IPv4 CIDR Calculator
- [x] Hardened Isolated HTML/CSS/JS WebView Playground
- [x] Unit & Robolectric test suite covering all core engines and security controls

## Upcoming Phases
- [ ] Phase 2 Full — API Collection Runner, Declarative Assertions, GraphQL & WebSocket Clients
- [ ] Phase 3 Full — Split Code Editor, Folding, Large-File Virtualized Buffer & Markdown Docs
- [ ] Phase 4 — SSH2 Client, PTY Terminal Emulator, SSH Key Manager, SFTP & Server Monitoring
- [ ] Phase 5 — Local SQLite Explorer, SQL Editor, Query Builder & Visual ER Schema Designer
- [ ] Phase 6 — JGit Local Repository Manager, Diff & GitHub API Integration
- [ ] Phase 7–10 — Language Toolkits, Apex Ecosystem IPC, Glance Widgets, Optional Self-Hosted Backend
