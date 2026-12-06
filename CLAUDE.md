# Student Hub (unofficial UPNG info app)
Offline-first Android app for University of Papua New Guinea students: links to official systems, guides, FAQs, notices with push, and survey links. Content is data (a JSON/Markdown bundle), so it can change without a Play release. Unofficial: no UPNG crest. Sign-in is planned only for native surveys (phase 3, not built).

## Stack (source of truth: gradle/libs.versions.toml)
- Kotlin 2.4.21 (not 2.5: Hilt 2.61 can't read 2.5 metadata), KSP 2.3.15, AGP 9.5.3 (built-in Kotlin), Gradle 9.6.0, JDK 17
- Compose BOM 2026.12.00 + Material 3, Navigation 3 1.2.2, Hilt 2.61, Room 2.8.5 (FTS4), WorkManager 2.12, DataStore 1.3, OkHttp 5.5.1, kotlinx.serialization 1.13, mikepenz markdown renderer 0.46, Custom Tabs (androidx.browser)
- Firebase BOM 35.2.0: Messaging + Crashlytics, only active when app/google-services.json exists
- minSdk 26, targetSdk 36, compileSdk 37.1 (Compose 1.13 needs it). applicationId `app.upnghub` (debug `app.upnghub.debug`), version 0.2.0 (code 2)

## Build, test, run
- `./gradlew assembleDebug` → app/build/outputs/apk/debug/
- `./gradlew testDebugUnitTest :core:network:test` (unit tests); `./gradlew :app:lintDebug`
- After editing seed-content/: `python3 scripts/build_seed.py` and commit app/src/main/assets/seed/ (CI fails if stale)
- Push sender check: `python3 scripts/push_notices.py --notices seed-content/notices.json --dry-run`
- Online sync is off unless `-Pupng.contentBaseUrl=https://…/v1/` is set (gradle.properties leaves it empty)
- Builds without Firebase: missing google-services.json skips the plugins, push alerts off. See docs/firebase-setup.md
- Cloud sandboxes can't reach dl.google.com, so Android builds are verified only in GitHub Actions (.github/workflows/android.yml: seed check, push dry run, tests, debug+release APKs, lint, `student-hub-debug-apk` artifact). Runs on main, claude/**, PRs. Each main build (or manual run) replaces the `preview` GitHub pre-release with `student-hub-preview.apk`
- Deploy: none yet. No Play release; release signing lives outside the repo (Play App Signing)

## Layout
- `app/`: MainActivity, HubApp (bottom bar: Home, Explore, Notices, More), `navigation/NavKeys.kt` (all NavKeys + upnghub:// deep links), `push/` (FCM service, notifier)
- `build-logic/convention/`: plugins upng.android.library|compose|feature, upng.hilt, upng.jvm.library
- `core/model` (pure Kotlin models), `core/network` (pure Kotlin DTOs, manifest client, ManifestDiff), `core/database` (Room), `core/data` (repositories, SyncManager, SyncWorker, DataStore prefs), `core/designsystem`, `core/ui`
- `feature/{home,explore,guide,faq,search,surveys,settings,notices}`
- `seed-content/` (source) → `scripts/build_seed.py` → `app/src/main/assets/seed/`
- `scripts/push_notices.py`: FCM sender for the future content-repo publish workflow
- Tests: app/src/test (DeepLinkTest, PushMessageTest), core/network/src/test (ManifestDiffTest, SeedBundleTest)

## Rules
- Features depend only on core modules, never on each other; the app module maps feature callbacks to NavKeys
- Room is the single source of truth; UI reads Room; sync applies changed collections in one transaction
- Room DB is version 2 and `notice_reads` holds user data. The builder still has `fallbackToDestructiveMigration`; the next schema change must add a real Migration/AutoMigration. Schema JSON (core/database/schemas) is not committed yet: generate and commit v2 before changing entities
- External systems open in Custom Tabs, never a WebView
- Pin versions in the version catalog; record why when pinning back (see comments there)
- Bundle schema changes: add optional fields only (unknown fields are ignored); breaking change = bump schemaVersion/minAppVersion
- Never commit app/google-services.json, keystores, or service-account keys

## How I want you to work
- You own architecture and design decisions; my notes are inspiration only. Aim for the best long-term, maintainable result for a simple, useful hub
- Make decisions and assumptions explicit; record them in docs/DECISIONS.md
- Work in phases on a branch, open a PR, and I review and merge (squash)
- Git tip: a branch built on unsquashed history conflicts with squashed main; merge main with `-s ours` when trees match

## Docs
docs/STATUS.md (where things stand), docs/PLAN.md (condensed plan + open questions), docs/DECISIONS.md, docs/ARCHITECTURE.md, docs/REFERENCE.md, docs/content.md (bundle format), docs/notices-and-push.md, docs/firebase-setup.md. Full plan doc: https://claude.ai/artifact/4sCmz6MzSLahghRKZiovWH
