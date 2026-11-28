# My Novel

**My Novel** is a dark-fantasy novel-writing studio for Android built with **Kotlin**, **Jetpack Compose**, and **Material 3**, paired with a standalone offline-ready **`index.html`** web build designed for direct HTML-to-APK conversion.

Inspired by the aesthetic of *The Unsung One: Vengeance of the Fallen Hero*, the studio uses deep midnight navy and obsidian backgrounds, dark royal blue and muted violet accents, restrained crimson highlights, and dedicated serif manuscript typography alongside clean sans-serif UI controls.

---

## Features

### Home Dashboard & Writing Goals
- Compact author header with customizable pen name, avatar, global search, and settings shortcuts.
- Featured **Continue Writing** hero card with cover artwork, status badge, progress bar, and live word/chapter/volume totals.
- Daily and weekly word targets, writing streak tracking, and a recent activity feed (created, edited, exported).
- Quick actions for creating novels, capturing quick notes, importing manuscripts, and managing backups.

### Novel Library & Organization
- Search by title, genre, or synopsis; filter by favorites and status (`Planning`, `Drafting`, `Revising`, `Completed`, `Published`).
- Grid and list layouts, sorting (last edited, title, word count, date created), custom collections, archiving, and novel duplication.
- Create new novels from templates or import existing manuscripts (`.txt`, `.md`, `.html`, `.json`, `.docx`, `.epub`).

### Novel Details, Volumes & Real-Time Chapter List
- Cover image picker via zero-permission Android Photo Picker (`PickVisualMedia`), metadata editor, and tags.
- Tabbed organization for **Chapters**, **Volumes**, and **Table of Contents**.
- **Real-time word counts, character counts, and progress bars** computed directly from each chapter's current manuscript content—syncing live as you type in the editor.
- Chapter reordering, duplication, volume assignment, and per-chapter metadata/notes.

### Distraction-Free Manuscript Editor
- Live word counter, undo/redo history, debounced auto-save + flush-on-exit persistence.
- Rich formatting toolbar (`Bold`, `Italic`, `Underline`, `H1`, `H2`, `Blockquote`, bullet lists, `Scene Break`, indentation) and **Find & Replace**.
- Customizable typography sheet: Lora / Playfair / Sans / Monospace fonts, Obsidian Dark or Parchment Light surface, font size, line spacing, page width, and typewriter padding.
- Focus mode toggle, **25-minute Writing Sprint (Pomodoro)** timer tracking session words written, ambient sound toggle, and quick previous/next chapter navigation.

### Story Bible & Workspace
- **Characters**: Profiles for role, appearance, personality, motivations, abilities, and arc.
- **Worldbuilding**: Categorized lore entries (kingdoms, magic systems, artifacts, factions).
- **Story Planning**: Act outlines, plot timelines, and beat cards.
- **Quick Notes**: Instant idea capture inbox.

### AI Writing Studio (Android App)
- Powered by **Firebase AI Logic** (`Firebase.ai`) and protected with Firebase App Check.
- Context-aware tools drawing from your novel's characters, worldbuilding lore, and active chapter or selected passage (brainstorming, scene expansion, rewriting, dialogue polish, and pacing feedback).

### Cloud Sync, Backup & Multi-Format Export
- **Firebase Auth & Cloud Firestore**: Google Sign-In via Jetpack `CredentialManager`, real-time cloud listeners, and conflict-aware snapshot restore governed by `firestore.rules`.
- **Google Drive & Google Docs**: Optional Drive backup snapshots and direct Google Docs export/import.
- **Local Export & Import**: Export manuscripts to **TXT**, **Markdown (`.md`)**, **HTML**, **DOCX**, **EPUB**, or full **JSON** library backups.

---

## Standalone `index.html` (HTML-to-APK Ready)

The repository root includes a self-contained single-file version at `/index.html`:
- Zero external CDN scripts/fonts, zero ES module imports, zero service workers, zero OAuth popups, and zero browser blocking dialogs.
- Persists your novels, chapters, characters, worldbuilding, story plans, and goals locally in `localStorage`.
- Includes a live **Chapters** switcher modal inside the editor, real-time chapter list word counts, `.txt`/`.md`/`.html`/`.json` export, file import, and an in-app **Download `index.html`** button under **Backup**.

---

## Tech Stack (Android)

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Architecture**: MVVM with `StudioViewModel`, `StateFlow`, and Kotlin Coroutines
- **Local Storage**: Room (`ksp`), Jetpack DataStore Preferences
- **Cloud & AI**: Firebase Auth, Cloud Firestore, Firebase AI Logic (`firebase-ai`), Firebase App Check, Jetpack `CredentialManager` (Google Sign-In)
- **Networking & Media**: Retrofit, OkHttp, Moshi, Coil
- **Testing**: JUnit 4, Robolectric (`4.16.1`), Kotlinx Coroutines Test

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                  # App module configuration (minSdk 24, targetSdk 36)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt
│       │   │   ├── audio/                # Ambient sound playback
│       │   │   ├── data/
│       │   │   │   ├── StudioRepository.kt
│       │   │   │   ├── ai/               # Firebase AI Logic writing assistant
│       │   │   │   ├── export/           # TXT, MD, HTML, DOCX, EPUB codecs
│       │   │   │   ├── local/            # Room database, DAOs, seed data
│       │   │   │   ├── prefs/            # DataStore editor preferences
│       │   │   │   └── remote/           # Firestore sync, Drive & Docs APIs
│       │   │   ├── firebase/             # Auth & Credential Manager helpers
│       │   │   ├── model/                # Domain models & word counter
│       │   │   └── ui/
│       │   │       ├── MyNovelApp.kt     # Root navigation shell
│       │   │       ├── components/       # Reusable cards, dialogs, covers
│       │   │       ├── screens/          # Dashboard, Library, Detail, Editor, Workspace, Search, Backup, Profile
│       │   │       ├── theme/            # Midnight Navy / Royal Blue / Black Orchid M3 theme & fonts
│       │   │       └── viewmodel/        # StudioViewModel & live draft state
│       │   └── res/                      # Custom adaptive icons, bundled fonts, generated cover/avatar art
│       └── test/java/com/example/        # Unit & Robolectric tests
├── gradle/libs.versions.toml             # Gradle Version Catalog
├── firebase-blueprint.json               # Firestore schema blueprint
├── firestore.rules                       # Firestore security rules
├── firestore.test.js                     # Firestore security rules tests
├── index.html                            # Self-contained offline web / HTML-to-APK edition
└── metadata.json
```

---

## Getting Started

### Prerequisites
- **Android Studio** (or Android SDK with `compileSdk 36`, JDK 11+)
- A configured **Firebase project** with:
  - Firebase Authentication (**Google Sign-In** enabled)
  - Cloud Firestore
  - Firebase AI Logic & App Check enabled
  - Your `app/google-services.json` placed in `/app/`

### Build & Run (Android)
1. Clone the repository and open it in Android Studio, or run from the command line:
   ```bash
   gradle :app:assembleDebug
   ```
   The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
2. Deploy Firestore security rules if setting up your own Firebase project:
   ```bash
   firebase deploy --only firestore:rules
   ```

### Run Tests
Run local JVM unit and Robolectric tests:
```bash
gradle :app:testDebugUnitTest
```

### Use the Standalone HTML Edition
- Open `/index.html` directly in any modern browser, or package `/index.html` as the entry file in an HTML-to-APK converter.
