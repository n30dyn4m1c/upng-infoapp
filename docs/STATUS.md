# Status (checked against the repo on 2026-12-06)

## On main (CI green)
- Phase 1, PR #1: Home (search, systems grid, popular guides, survey card, pull to refresh), Explore/topics, systems directory, Markdown guides with "last checked", FAQs with topic chips, offline FTS4 search, external survey links, More (data saver, content status, about, privacy), bundled seed, manifest sync code, Custom Tabs.
- Phase 2, PR #2: Notices tab (pinned, category chips, unread dots, tab badge, mark all read), notice detail, notices on Home and in search, alert settings, FCM topic subscriptions, two channels, push tap opens notice, scripts/push_notices.py, Room v2 with `notice_reads`.
- Version 0.2.0 (code 2). Not yet tested on a real phone by Claude.

- PR #3: each main build replaces the `preview` pre-release (student-hub-preview.apk) on the GitHub releases page.

## In progress
- Nothing open.

## Next, in priority order
1. Phase 2 leftovers: "Was this helpful?" and "Report an error".
2. Content repo `upng-hub-content`: Decap CMS, JSON Schemas, publish.yml (build bundle, deploy to Firebase Hosting /v1/, run push_notices.py). Then set `upng.contentBaseUrl`.
3. Firebase project (Crashlytics, FCM, Hosting) and owners; add google-services.json to CI via a secret.
4. Play Store release (signing, listing). Baseline Profiles.
5. Phase 3: Google sign-in, native surveys in Firestore, rules tests, Remote Config switches.
6. Phase 4: bookmarks, home-screen widget, Tok Pisin content, web version of guides.

## Known problems and gaps
- Online sync is off: `upng.contentBaseUrl` is empty and no hosted bundle exists, so the app runs on bundled seed content only.
- Push is inert: no Firebase project, so the app subscribes to nothing and alerts say they aren't set up.
- Room still uses `fallbackToDestructiveMigration` although `notice_reads` is user data, and the exported schema (core/database/schemas) isn't committed. Fix before the next schema change.
- Seed is small: 10 topics, 9 guides, 17 FAQs, 12 links, 1 notice, 0 surveys. Plan target ~40 guides, 150 FAQs, 30 links.
- Device checks not done: cold start on a 2 GB phone, flight mode, TalkBack, 200% font.
