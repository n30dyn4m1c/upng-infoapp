# UPNG ICT Services

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Platforms: Android and web](https://img.shields.io/badge/Platforms-Android%20%7C%20Web-0E3A5C.svg)

**ICT help for University of Papua New Guinea students, on Android and the web, even with no connection.**

UPNG ICT Services helps students fix common ICT problems themselves and reach the university's **ICT Division** when they can't. It works offline, because students most need ICT help when the Wi-Fi or internet isn't working.

> **Branding.** The UPNG crest, name and motto may only be used with UPNG's written authorisation and approved artwork. The crest is not in the repository yet, so the app shows the wordmark until it is added (see [brand-assets/README.md](brand-assets/README.md)).

## ICT services covered

| Service | What students can find |
|---|---|
| **Wi-Fi and internet** | Where campus Wi-Fi works, how to connect, what to do when it fails, why the internet is slow and how to make the most of it |
| **Student email** | When your Google-based UPNG email is ready, your address and first password, resetting a forgotten password, what to do if someone else got in |
| **Logins and passwords** | Signing in to the Student Portal (UIS) and the right Moodle site for your campus (Waigani, Taurama, Open College) |
| **Student ID card** | Getting your card, and what to do if it's lost, stolen or damaged |
| **PC repairs and devices** | Reporting faulty university computers, printers and projectors, preparing a computer for repair, fixing common problems yourself |
| **Staying safe online** | Spotting scams, fake Wi-Fi hotspots and look-alike sites, protecting your accounts |
| **Reporting a problem** | Who the ICT Division is, its five teams, and what to include so they can help quickly |

Every service has step-by-step guides, common questions, the official links and who to contact. **Get help now** puts the ICT Division, Uniforce Security (for stolen devices or ID cards) and the police one tap away.

## What's in the app

| Feature | Where |
|---|---|
| Home: search, **Get help now**, your campus's systems, ICT setup checklist, popular guides, offline banner | `feature/home` |
| Browse the services above, all UPNG systems, ICT contacts, the checklist and all questions | `feature/explore` |
| Guides with an **In short** answer first, then steps, links, who can help, who checked it and when, and an out-of-date warning. Save, share and report a problem | `feature/guide` |
| **Get help now**: tap to call or email, works offline | `feature/help` |
| **ICT setup checklist**: activate email, change your password, sign in to the Student Portal and Moodle, connect to Wi-Fi, get your ID card | `feature/saved` |
| Questions with filters by service | `feature/faq` |
| Offline search across guides, questions, contacts and links, including local terms ("wifi", "uis", "id card") | `feature/search` |
| ICT service changes and outages from official notices | `feature/dates` |
| Welcome screen asking your campus and student type (optional, stored only on the phone), settings, data saver, about, privacy | `feature/onboarding`, `feature/settings` |

Not yet: ICT outage alerts by push notification, help desk tickets, sign-in, the iOS app.

## Web app

The same content is published as a small web app that works offline and can be installed from the browser. Every guide has its own address (for example `guides/connecting-to-campus-wifi/`) that students can share on WhatsApp or Facebook.

```bash
python3 scripts/build_web.py                 # writes web/dist/
python3 -m http.server -d web/dist 8000      # open http://localhost:8000
```

- No framework or build tool, only Python 3. Pages work without JavaScript, and the whole site is about 160 KB.
- `web/static/app.js` adds search, saved guides, the checklist, campus filtering and the out-of-date warning. Saved guides, checklist ticks and campus stay in the browser on that device.
- `web/static/sw.js` saves every page on the device after the first visit.
- Links are relative, so `web/dist/` can be served from any static host or folder (GitHub Pages, Firebase Hosting, a UPNG web server). It isn't hosted anywhere yet.

The **Web app** GitHub Actions workflow builds the site on every change and uploads it as the `upng-ict-web` artifact. `web/dist/` is not committed.

## Content and accuracy

All content lives in `seed-content/` as Markdown guides and JSON files, and both the Android app and the web app are built from it. The ICT Division can change content without an app release. See [docs/content.md](docs/content.md) for the format and the editing process.

Facts come from UPNG's official [Information & Communication Technology](https://www.upng.ac.pg/about-upng/facilities-services/information-communication-technology) page and the official student email activation guide. **Never add a phone number, Wi-Fi name, fee or procedure that isn't on an official UPNG page or confirmed by the ICT Division.**

Still to be confirmed by the ICT Division:

- [ ] A direct ICT help desk phone number and email (the app uses the university's main numbers and asks students to ask for the ICT Division)
- [ ] The campus Wi-Fi network name, how to sign in, and which areas are covered
- [ ] How and where student ID cards are issued and replaced, and any fee
- [ ] Whether ICT repairs students' own laptops and phones
- [ ] Opening hours and location of the ICT Division

After editing `seed-content/`, run `python3 scripts/build_seed.py` and commit `app/src/main/assets/seed/`. The script checks every reference, link and phone number, and prints guides that are due for review.

## Build the Android app

Requirements: JDK 17+, Android SDK with platform 37 (Android Studio will install it).

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest :core:network:test :core:model:test
./gradlew :app:lintDebug
```

The build works **without Firebase**. When `app/google-services.json` is missing, Crashlytics stays inactive. See [docs/firebase-setup.md](docs/firebase-setup.md).

GitHub Actions checks the bundled content, runs unit tests and lint, builds debug and release APKs on every push, and uploads the debug APK so you can install it on a phone.

**Report a problem:** set `-Pupng.feedbackEmail=<address>` to send reports to the content team by email. Without it, the app opens UPNG's Contact Us page.

**Online content updates (optional):** by default the app uses only its built-in content. To let it fetch updates, set the base URL of a published content bundle (the folder that holds `manifest.json`):

```bash
./gradlew assembleDebug -Pupng.contentBaseUrl=https://example.web.app/v1/
```

## Project structure

```
app/                  Application, MainActivity, navigation, bottom bar, deep links
build-logic/          Convention plugins (android library, compose, hilt, feature, jvm)
core/model/           Pure Kotlin models and rules (campus, freshness, key dates)
core/network/         Pure Kotlin: content bundle format, manifest client
core/database/        Room database and FTS4 search index
core/data/            Repositories, content sync, seed import, settings
core/designsystem/    UPNG theme, components, icons for each ICT service
core/ui/              Markdown rendering, shared rows, Custom Tabs
feature/*             One module per screen; features depend only on core modules
seed-content/         The content: ICT guides (Markdown) and JSON
scripts/build_seed.py Checks seed-content/ and writes the app's built-in content
scripts/build_web.py  Builds the web app from seed-content/
web/static/           The web app's CSS, JavaScript, service worker and icon
brand-assets/         Brand usage rules (crest artwork not yet added)
docs/                 Content format, design proposal, Firebase setup
```

Stack: Kotlin 2.4, Jetpack Compose (Material 3), Navigation 3, Hilt, Room (FTS4), WorkManager, DataStore, OkHttp, kotlinx.serialization. minSdk 26, targetSdk 36. The Android package (`app.upnghub`) and deep-link scheme were kept from the earlier student information app, so existing installs update in place.

## Deep links

`upnghub://guide/{slug}`, `upnghub://topic/{slug}`, `upnghub://faqs`, `upnghub://search`, `upnghub://systems`, `upnghub://help`, `upnghub://contacts`, `upnghub://dates`, `upnghub://saved`, `upnghub://checklist`, `upnghub://surveys`

```bash
adb shell am start -a android.intent.action.VIEW -d "upnghub://guide/connecting-to-campus-wifi" app.upnghub.debug
```

## License

This project is licensed under the [MIT License](LICENSE).

## Author

**Neo Malesa** — [n30dyn4m1c](https://github.com/n30dyn4m1c)
