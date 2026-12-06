# Student Hub for UPNG (unofficial)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
![Platform: Android](https://img.shields.io/badge/Platform-Android-3DDC84.svg)
![Language: Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg)

**Offline-first Android app for UPNG students with guides, FAQs and official links — Kotlin, Jetpack Compose, Room FTS4.**

An offline-first Android app that helps University of Papua New Guinea students find information and official links fast: how to register, pay fees, activate student email, find the right Moodle site, and more.

> **Unofficial.** This app is not made or endorsed by UPNG and does not use the UPNG crest. It links to UPNG's official systems and tells students to follow official notices.

This repository follows the [technical plan](https://claude.ai/artifact/4sCmz6MzSLahghRKZiovWH). It currently implements **phase 1 (read-only hub)** and **phase 2 (notices and push)**.

## What's in phase 1

| Feature | Where |
|---|---|
| Home: search, UPNG systems grid, popular guides, open-survey card, pull to refresh | `feature/home` |
| Explore: topic list, topic pages (guides, FAQs, official links), all-systems directory | `feature/explore` |
| Guides rendered from Markdown with "last checked" date and source | `feature/guide` |
| FAQs with topic filter chips | `feature/faq` |
| Offline full-text search (Room FTS4) | `feature/search` |
| Linked (external) surveys | `feature/surveys` |
| More: data saver, content status / check for updates, about, privacy | `feature/settings` |
| Bundled seed content, so the app works on first launch with no signal | `seed-content/` → `app/src/main/assets/seed/` |
| Manifest-based content sync (ETag + content hashes), WorkManager every 12 h | `core/data` |
| External systems open in Custom Tabs, never a WebView | `core/ui` |

## What's in phase 2

| Feature | Where |
|---|---|
| Notices tab: newest first, pinned on top, category filter chips, unread dots and tab badge, mark all read | `feature/notices` |
| Notice detail: urgent and expired banners, official-source button, attachment links, share | `feature/notices` |
| Pinned and latest notices on Home; notices in offline search | `feature/home`, `feature/search` |
| Notices in the content bundle, cached in Room; read state kept on the phone; expired notices hidden | `core/network`, `core/database`, `core/data` |
| FCM topic subscriptions (`all` by default, plus campus, new-student and postgraduate topics) with an alert settings screen | `core/data`, `feature/notices`, `app/push` |
| Notification channels: Urgent (sound) and Notices (quiet); Android 13+ permission asked after the first notice view | `app/push`, `feature/notices` |
| Push tap opens the notice (`upnghub://notice/{id}`), syncing it first if needed; console pushes with a `noticeId` work too | `app` |
| Publish-side sender with duplicate protection: `scripts/push_notices.py` | `scripts/` |

See [docs/notices-and-push.md](docs/notices-and-push.md).

Not yet: "Was this helpful?" and "Report an error" (also listed under phase 2 in the plan), the `upng-hub-content` repository and its publish workflow, native surveys and Google sign-in (phase 3), bookmarks (phase 4). Baseline Profiles are also still to do.

Project docs: [CLAUDE.md](CLAUDE.md) and [docs/](docs/) (status, decisions, architecture, reference, condensed plan).

## Build

Requirements: JDK 17+, Android SDK with platform 37 (Android Studio will install it).

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest :core:network:test
```

The build works **without Firebase**. When `app/google-services.json` is missing, the Google Services and Crashlytics plugins are skipped, Crashlytics stays inactive, and push alerts are off (notices still work). See [docs/firebase-setup.md](docs/firebase-setup.md).

GitHub Actions builds debug and release APKs, runs unit tests and lint on every push, and uploads the debug APK as a build artifact. Each build of `main` also refreshes the `preview` pre-release on the Releases page, so testers can download `student-hub-preview.apk` straight to a phone.

### Content server (optional)

By default the app runs on its bundled seed content only. To turn on online updates, set the base URL of a published content bundle (the folder that holds `manifest.json`) in `gradle.properties` or on the command line:

```bash
./gradlew assembleDebug -Pupng.contentBaseUrl=https://example.web.app/v1/
```

See [docs/content.md](docs/content.md) for the bundle format and how to edit the seed.

## Project structure

```
app/                  Application, MainActivity, Navigation 3 back stack, bottom bar, deep links, push service
build-logic/          Convention plugins (android library, compose, hilt, feature, jvm)
core/model/           Pure Kotlin models: Topic, Guide, Faq, Link, Survey, Notice, PushTopic
core/network/         Pure Kotlin: bundle DTOs (kotlinx.serialization), manifest client (OkHttp)
core/database/        Room entities, DAO, FTS4 search index
core/data/            Repositories (content, notices, alert settings), SyncManager, SyncWorker, seed import, DataStore settings
core/designsystem/    Theme (Material 3 + dynamic colour), icons, shared components
core/ui/              Markdown rendering, link/guide/FAQ rows, Custom Tabs, top bar
feature/*             One module per feature; features depend only on core modules
seed-content/         Source for the bundled seed (Markdown guides + JSON)
scripts/build_seed.py Validates seed-content/ and writes app/src/main/assets/seed/
scripts/push_notices.py Sends FCM pushes for newly published notices (publish pipeline)
```

Stack: Kotlin 2.4 (Hilt does not support 2.5 metadata yet), AGP 9.5 (built-in Kotlin), Gradle 9.6, Compose BOM 2026.12.00 (Material 3 1.5), Navigation 3 1.2, Hilt 2.61, Room 2.8 (FTS4), WorkManager 2.12, DataStore 1.3, OkHttp 5, kotlinx.serialization, mikepenz Markdown renderer. minSdk 26, targetSdk 36, compileSdk 37.1.

## Deep links

`upnghub://notice/{id}`, `upnghub://notices`, `upnghub://alerts`, `upnghub://guide/{slug}`, `upnghub://topic/{slug}`, `upnghub://faqs`, `upnghub://search`, `upnghub://surveys`, `upnghub://systems`

These links also work inside guide and notice Markdown, so notices can point to guides.

```bash
adb shell am start -a android.intent.action.VIEW -d "upnghub://notice/welcome-notices" app.upnghub.debug
```

## License

This project is licensed under the [MIT License](LICENSE).

## Author

**Neo Malesa** — [n30dyn4m1c](https://github.com/n30dyn4m1c)
