# Architecture (as built; planned parts marked)

## Data flow
Built: seed-content/ → scripts/build_seed.py → app/src/main/assets/seed/ (bundle) → SyncManager.ensureSeeded() → Room → ViewModels → Compose.
Built but switched off: SyncManager.sync() → hosted manifest.json at `upng.contentBaseUrl` (empty today).
Planned: editor → Decap CMS → PR in `upng-hub-content` → publish.yml (validate, build bundle, deploy to Firebase Hosting /v1/, run push_notices.py) → app sync.

## Modules
- app: MainActivity, HubApp (Navigation 3 back stack, bottom bar), navigation/NavKeys.kt, push/ (HubMessagingService, NoticeNotifier, FirebasePushRegistrar, PushMessage), AppModule (ContentConfig from BuildConfig).
- core:model (pure Kotlin), core:network (pure Kotlin: BundleDtos, ContentClient on OkHttp, ManifestDiff), core:database (HubDatabase, ContentDao, Entities), core:data (ContentRepository, NoticeRepository, NotificationSettingsRepository, SyncManager, SyncWorker, ContentWriter, HubPreferences on DataStore, PushRegistrar interface), core:designsystem, core:ui.
- feature:* depend on core:model, data, designsystem, ui only (AndroidFeatureConventionPlugin). No core:auth yet.

## Content bundle (schema version 1; docs/content.md)
- manifest.json: `schemaVersion`, `builtAt`, `minAppVersion`, `collections: {name: {file, hash, count}}`.
- `<collection>.<hash>.json` for topics, guides, faqs, links, surveys, notices. Unknown fields ignored. Newer schemaVersion or higher minAppVersion → bundle skipped.
- Hosted extra (planned): `pushed-notices.json` next to the manifest = sent-id list for push dedupe.
- Item fields (BundleDtos.kt): Topic(slug, title, icon, summary, order); Guide(slug, topic, title, summary, body, reviewedAt, owner, related, popular); Faq(id, topic, question, answer); Link(id, title, url, description, topic?, system, loginGuide?, order); Survey(id, title, description, opensAt?, closesAt?, type="external", url?, requiresSignIn); Notice(id, title, body, category, publishedAt, expiresAt?, pinned, urgent, source, sourceUrl?, links[{title,url}]) plus pipeline-only push, pushTopic, pushText.

## Sync (core:data)
- ensureSeeded(): imports the APK seed on first launch or when the app ships a newer seed (builtAt), resets ETag.
- sync(): if enabled, fetch manifest with If-None-Match, diff hashes, download changed collections, apply in one transaction. Skips if last success < 6 h unless forced.
- Triggers: app start (6 h rule), pull to refresh / "check for updates", SyncWorker every 12 h, one-off syncSoon() after a push. Data saver → unmetered network only.

## Room (upng-hub.db, version 2, exportSchema = true)
Tables: topics, guides, faqs, links, surveys, notices, notice_reads (user data), collection_state (per-collection hash), search_index (FTS4 over guides, FAQs, links, topics, notices). Expired notices are hidden from lists but still open from links and pushes.

## Navigation and deep links
Tabs: Home, Explore, Notices, More. Other keys: Topic, Guide, Notice, Faqs(topic?), Systems, Search, Surveys, NotificationSettings, About, Privacy.
`upnghub://notice/{id}`, notices, alerts, guide/{slug}, topic/{slug}, faqs[/{topic}], search, surveys, systems. Also work inside guide/notice Markdown. Push extras `noticeId` or `link` open screens too.

## Push (FCM)
- Topics: all (default), campus-waigani, campus-taurama, first-year, postgraduate (PushTopic enum + PUSH_TOPICS in both scripts; adding one needs an app release).
- Data message: `data {noticeId, title, body, urgent, link?}`, android priority normal/high, ttl 86400s, collapse_key = noticeId.
- Channels: `urgent` (high), `general` (low, FCM default channel).
- Sender: scripts/push_notices.py (FCM HTTP v1, service account via GOOGLE_APPLICATION_CREDENTIALS; skips notices older than 72 h, future, or expired).
- No FCM token leaves the device.

## Planned, not built
Phase 3: core:auth (Google via Credential Manager + Firebase Auth, student domain), native surveys in Firestore (single/multi choice, 1-5 rating, short text; write-once per user; no client reads of others' responses), Remote Config switches. Maintenance workflows in the content repo: stale-content.yml (monthly), link-check.yml (weekly).
