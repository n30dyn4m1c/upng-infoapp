# Decisions (newest first within each group)

## Build and tooling
- Kotlin 2.4.21, not 2.5: Hilt 2.61 can't read Kotlin 2.5 metadata. Move up when Dagger supports it.
- compileSdk 37.1 (targetSdk 36): Compose 1.13 requires compileSdk 37.1.
- Firebase is optional at build time: Google Services and Crashlytics plugins apply only when app/google-services.json exists, so the app and CI build without a Firebase project. The file stays out of Git so each environment uses its own project.
- Android builds verified in GitHub Actions only: the cloud sandbox can't reach Google Maven or the SDK.
- Convention plugins in build-logic/ instead of repeated Gradle config.
- PR #3: every main build replaces a rolling `preview` GitHub pre-release with the debug APK, so testers can install from a phone without signing in to GitHub.

## Repo, branding, process
- Unofficial app: name "Student Hub", applicationId app.upnghub, no crest. Why: official status unconfirmed. Rejected for now: UPNG name and crest.
- One app repo, n30dyn4m1c/upng-infoapp (public). Content repo `upng-hub-content` planned, not created.
- `main` created with a README stub (user approved). PRs squash-merged after user review.
- Claude owns architecture and design decisions; the user's notes are inspiration only.

## Notices and push (phase 2)
- FCM topics, no token server: all (default on), campus-waigani, campus-taurama, first-year, postgraduate.
- Pushes are data messages carrying only noticeId, title, short body, urgent flag; the app syncs and opens the notice. Console pushes with a `noticeId` data key also work.
- Duplicate protection in layers: sent-id list (pushed-notices.json next to the hosted manifest), FCM collapse_key, one notification id per notice.
- Two channels: urgent (sound, heads-up) and general (quiet). Android 13+ permission asked after the first notice view, not at launch.
- Read state is user data kept only on the phone (Room `notice_reads`).
- Sync after a push is a normal one-off WorkManager job, not expedited (expedited needs a foreground service on Android 11 and older).

## Architecture (plan, Dec 2026)
- D1 Native Kotlin + Compose. Rejected: Flutter, React Native, PWA (weak push/offline), WebView wrapper.
- D2 Content as a static JSON/Markdown bundle from Git, served by Firebase Hosting. Rejected: Firestore/Remote Config as CMS (cost, limits, no review), custom backend, Strapi/Directus.
- D3 Offline-first: Room is the single source of truth; APK ships a seed snapshot; Room FTS search.
- D4 Content-addressed collection files cached forever; only manifest.json is re-checked (ETag).
- D5 FCM topics (see above).
- D6 Sign-in only at the survey boundary (Google via Credential Manager + Firebase Auth, student domain). Not built.
- D7 Surveys: v1 external form links (built), v3 native surveys in Firestore (not built).
- D8 Remote Config only for switches, never content. Not built.
- D9 External systems in Custom Tabs, never WebView (keeps the app out of the credential path).
- D10 Feature modules, single activity, Hilt, Navigation 3. Features never depend on each other.
- Content editing: Decap CMS over the content repo with PR review. Not built.
- Hosting: Firebase Hosting on Blaze with a US$10 budget alert. Not set up.
