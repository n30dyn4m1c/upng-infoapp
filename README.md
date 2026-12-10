# UPNG ICT Services

The ICT help app of the University of Papua New Guinea: campus Wi-Fi and internet, student email, logins and passwords, student ID cards, PC repairs and staying safe online, with the ICT Division's contacts, even with no connection.

> **Scope.** The app started as a general student information app (registration, fees, library, clinic). It now covers **UPNG ICT Services** only. The app shell, offline sync and search are unchanged; the content in `seed-content/` was rewritten around ICT topics.

The design is set out in [docs/official-app-redesign-proposal.md](docs/official-app-redesign-proposal.md). This repository implements **phase 1 on Android**. iOS follows the same design and content bundle (proposal section 3). The web app is in `web/` (see [Web app](#web-app)).

> **Branding.** The UPNG crest, name and motto may only be used with UPNG's written authorisation and approved artwork. The crest is not in the repository yet: the app shows the wordmark until it is added (see [brand-assets/README.md](brand-assets/README.md)).

## What's in phase 1

| Feature | Where |
|---|---|
| Welcome screen with two optional setup questions (campus, student type), stored only on the phone | `feature/onboarding` |
| Home: search, **Get help now** (ICT Division, security, emergencies), "Right now" key-date cards, your campus's systems, ICT setup checklist, popular guides, offline banner | `feature/home` |
| Browse: task groups, systems directory, offices and contacts, checklist, all questions | `feature/explore` |
| Guides in a structured template: **In short** answer, steps, forms and links (with file sizes), who can help, owner and review dates, out-of-date warning, save, share, report a problem | `feature/guide` |
| **Get help now** (ICT Division, Uniforce Security and police, tap to call, works offline) and the contact directory | `feature/help` |
| ICT service changes and key dates from official notices | `feature/dates` |
| Saved guides and the ICT setup checklist | `feature/saved` |
| FAQs with filters | `feature/faq` |
| Offline full-text search with local synonyms, across guides, questions, contacts and links | `feature/search` |
| Settings: about you, data saver, content status, report a problem, about, privacy | `feature/settings` |
| Bundled seed content, so the app works on first launch with no signal | `seed-content/` → `app/src/main/assets/seed/` |
| Manifest-based content sync (ETag + content hashes), WorkManager every 12 h | `core/data` |
| External systems open in Custom Tabs, never a WebView | `core/ui` |
| UPNG brand theme (navy, gold, brown; no dynamic colour), serif headings | `core/designsystem` |

Not yet: notices and push (phase 2), sign-in and personal records (phase 3), the iOS app, offline PDF downloads, Baseline Profiles. Staff self-publishing is deferred: the content team edits `seed-content/` (see [docs/content.md](docs/content.md)).

## Web app

The same content is also published as a small web app (a static site that works offline and can be installed from the browser), built from `seed-content/` by `scripts/build_web.py`. There is no framework or build tool, only Python 3:

```bash
python3 scripts/build_web.py                 # writes web/dist/
python3 -m http.server -d web/dist 8000      # open http://localhost:8000
```

- Every guide and task group has its own shareable URL (`guides/connecting-to-campus-wifi/`). Pages work without JavaScript.
- `web/static/app.js` (about 9 KB) adds search, saved guides, the ICT setup checklist, campus filtering and the out-of-date warning. Your campus, saved guides and checklist ticks are kept in the browser on that device only.
- `web/static/sw.js` saves every page on the device after the first visit, so the site works offline.
- All links are relative, so `web/dist/` can be served from any static host or subfolder (GitHub Pages, Firebase Hosting, a UPNG web server).

The **Web app** GitHub Actions workflow builds the site on every content or web change and uploads it as the `upng-ict-web` artifact. `web/dist/` is not committed.

## Build

Requirements: JDK 17+, Android SDK with platform 37 (Android Studio will install it).

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest :core:network:test :core:model:test
```

The build works **without Firebase**. When `app/google-services.json` is missing, the Google Services and Crashlytics plugins are skipped and Crashlytics stays inactive. See [docs/firebase-setup.md](docs/firebase-setup.md).

GitHub Actions builds debug and release APKs, runs unit tests and lint on every push, and uploads the debug APK as a build artifact you can install on a phone.

### Report a problem

Set `-Pupng.feedbackEmail=<address>` to send "Report a problem" to the content team by email. Without it, the app opens UPNG's Contact Us page.

### Content server (optional)

By default the app runs on its bundled seed content only. To turn on online updates, set the base URL of a published content bundle (the folder that holds `manifest.json`) in `gradle.properties` or on the command line:

```bash
./gradlew assembleDebug -Pupng.contentBaseUrl=https://example.web.app/v1/
```

See [docs/content.md](docs/content.md) for the bundle format and how to edit the seed.

## Project structure

```
app/                  Application, MainActivity, Navigation 3 back stack, bottom bar, deep links
build-logic/          Convention plugins (android library, compose, hilt, feature, jvm)
core/model/           Pure Kotlin models and rules (audience, freshness, key dates)
core/network/         Pure Kotlin: bundle DTOs (kotlinx.serialization), manifest client (OkHttp)
core/database/        Room entities, DAO, FTS4 search index
core/data/            Repositories, SyncManager, SyncWorker, seed import, DataStore settings
core/designsystem/    UPNG theme, brand components (BrandMark, InShortCard, banners), icons
core/ui/              Markdown rendering, link/guide/FAQ rows, Custom Tabs, top bar
feature/*             One module per feature; features depend only on core modules
brand-assets/         Brand usage rules (crest artwork is restricted and not yet added)
seed-content/         Source for the bundled seed (Markdown guides + JSON)
scripts/build_seed.py Validates seed-content/ and writes app/src/main/assets/seed/
```

Stack: Kotlin 2.4 (Hilt does not support 2.5 metadata yet), AGP 9.5 (built-in Kotlin), Gradle 9.6, Compose BOM 2026.12.00 (Material 3 1.5), Navigation 3 1.2, Hilt 2.61, Room 2.8 (FTS4), WorkManager 2.12, DataStore 1.3, OkHttp 5, kotlinx.serialization, mikepenz Markdown renderer. minSdk 26, targetSdk 36, compileSdk 37.1.

## Content topics

| Task group | Guides |
|---|---|
| Wi-Fi and internet | Connecting to campus Wi-Fi, Internet on campus |
| Student email | Activating your student email, Email password and sign-in problems |
| Logins and passwords | Logging in to the Student Portal (UIS), Using Moodle |
| Student ID card | Your student ID card |
| PC repairs and devices | Getting a computer repaired |
| Staying safe online | Staying safe online |
| About ICT Services | Reporting an ICT problem |

Facts come from UPNG's [Information & Communication Technology](https://www.upng.ac.pg/about-upng/facilities-services/information-communication-technology) page. UPNG publishes no direct ICT help desk number, Wi-Fi network name, or ID card procedure yet, so the app points students to the ICT Division through the university's main numbers and marks those details as being confirmed. Add them to `seed-content/` once the ICT Division confirms them.

The package name, `upnghub://` deep-link scheme and module names are unchanged, so existing installs update in place.

## Deep links

`upnghub://guide/{slug}`, `upnghub://topic/{slug}`, `upnghub://faqs`, `upnghub://search`, `upnghub://surveys`, `upnghub://systems`, `upnghub://help`, `upnghub://contacts`, `upnghub://dates`, `upnghub://saved`, `upnghub://checklist`

```bash
adb shell am start -a android.intent.action.VIEW -d "upnghub://guide/connecting-to-campus-wifi" app.upnghub.debug
```

## License

This project is licensed under the [MIT License](LICENSE).

## Author

**Neo Malesa** — [n30dyn4m1c](https://github.com/n30dyn4m1c)
