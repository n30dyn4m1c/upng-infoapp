# UPNG ICT Services
Offline-first Android app and static web app that help University of Papua New Guinea students with ICT: campus Wi-Fi and internet, student email, logins and passwords, student ID cards, PC repairs, staying safe online, and reaching the ICT Division. Content is data (a JSON/Markdown bundle), so it changes without an app release. Read-only: no sign-in.

## Stack (source of truth: gradle/libs.versions.toml)
- Kotlin 2.4.21 (not 2.5: Hilt 2.61 can't read 2.5 metadata), AGP 9.5.3 (built-in Kotlin), Gradle 9.6, JDK 17
- Compose BOM 2026.12.00 + Material 3, Navigation 3, Hilt 2.61, Room 2.8.5 (FTS4), WorkManager, DataStore, OkHttp 5, kotlinx.serialization, mikepenz Markdown renderer, Custom Tabs
- Firebase Crashlytics only when app/google-services.json exists
- minSdk 26, targetSdk 36, compileSdk 37.1. applicationId `app.upnghub` (kept so installs update in place)
- Web: plain Python 3 build script, hand-written HTML/CSS/JS, a service worker. No framework, no npm

## Build, test, run
- `./gradlew assembleDebug`; `./gradlew testDebugUnitTest :core:network:test :core:model:test`; `./gradlew :app:lintDebug`
- After editing seed-content/: `python3 scripts/build_seed.py` and commit app/src/main/assets/seed/ (CI fails if stale)
- Web: `python3 scripts/build_web.py` → web/dist/ (not committed); preview with `python3 -m http.server -d web/dist 8000`
- Cloud sandboxes can't reach dl.google.com, so Android builds are verified only in GitHub Actions (.github/workflows/android.yml). web.yml builds the site and uploads the `upng-ict-web` artifact
- Deploy: none yet. The web app has no host yet (GitHub Pages, Firebase Hosting or a UPNG server are all fine: links are relative)

## Layout
- `app/`: MainActivity, HubApp (bottom bar), `navigation/NavKeys.kt` (NavKeys + upnghub:// deep links)
- `build-logic/convention/`: convention plugins (android library, compose, feature, hilt, jvm)
- `core/model`, `core/network` (pure Kotlin), `core/database` (Room), `core/data`, `core/designsystem` (theme, `Icons.kt` maps topic icon names), `core/ui`
- `feature/{onboarding,home,explore,guide,help,troubleshoot,dates,saved,faq,search,settings,surveys}`
- `seed-content/` (source) → `scripts/build_seed.py` → `app/src/main/assets/seed/`; `scripts/build_web.py` + `web/static/` → `web/dist/`

## Rules
- Features depend only on core modules, never on each other
- Room is the single source of truth; sync applies changed collections in one transaction
- External systems open in Custom Tabs (Android) or the real site (web), never a WebView. Never ask for passwords
- Bundle schema changes: optional fields only; a breaking change bumps schemaVersion/minAppVersion
- Content accuracy: never add a phone number, Wi-Fi name, date, fee or procedure that isn't on an official UPNG page or confirmed by the ICT Division. Mark unconfirmed details with a contact `note`
- Never commit app/google-services.json, keystores or service-account keys

## Docs
README.md, docs/content.md (bundle format and editing), docs/official-app-redesign-proposal.md (design), docs/firebase-setup.md, brand-assets/README.md (crest usage rules)

- [docs/DECISIONS.md](docs/DECISIONS.md): what Neo has decided. Read it before starting, and add an entry when Neo makes a decision.
