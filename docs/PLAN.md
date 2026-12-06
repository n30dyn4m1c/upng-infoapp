# Technical plan (condensed)

Condensed from the plan doc (6 Dec 2026): https://claude.ai/artifact/4sCmz6MzSLahghRKZiovWH. Where the build differs, the code wins; differences are listed at the end. Decisions D1-D10 are in DECISIONS.md.

## Summary
Native Android app (Kotlin + Compose), offline-first. All content (links, guides, FAQs, notices, survey definitions) comes from a small versioned bundle published from Git, edited in a web CMS, picked up within hours with no Play release. Firebase handles push, crash reports and, only for surveys, sign-in and response storage. No custom server.

## Information architecture
- Organised by topic ("I need to register"), not content type. The Topic page gathers guides, FAQs and official links; most questions end there, two taps from launch.
- Tabs: Home (search, pinned/latest notices, top-8 systems grid, popular guides, open survey card), Explore (topics, all-systems directory), Notices (category chips, unread dots), More (surveys, notification topics, account only when signed in, data saver, about, feedback, privacy).
- Launch topics: getting started/orientation; registration/enrolment; fees and finance; academic info; library; ICT and accounts; student services; accommodation; campus life and safety; campuses and contacts (Waigani, Taurama, Open College). Topics are data.
- Public vs signed-in: only native surveys need sign-in, isolated in feature:surveys + core:auth. Everything else works if sign-in breaks.

## Features by phase
| Feature | Sign-in | Phase |
|---|---|---|
| Systems directory, topics, guides, FAQs, offline search, offline access, linked surveys | No | 1 |
| Notices, push (per-topic opt-in, quiet except Urgent), "Was this helpful?" / "Report an error" | No | 2 |
| Native surveys (one response per student) | Yes | 3 |
| Bookmarks (device only) | No | 4 |

## Stack choices not yet in the code
Retrofit + 10 MB OkHttp cache, Coil 3 (images, data-saver aware), Credential Manager + Google ID + Firebase Auth, Remote Config, Firestore, Baseline Profiles + App Bundle, Robolectric / Compose UI / Roborazzi tests, Renovate or Dependabot.

## Content pipeline (planned)
- Repo `upng-hub-content`; Decap CMS 3.x at /admin (GitHub login, rich-text widget; old Markdown widget deprecated). Save = draft branch + PR; second editor reviews; publish merges. Single publisher may push urgent notices.
- publish.yml: validate JSON Schemas, unique slugs, references; build bundle; deploy to Firebase Hosting under /v1/ (a breaking schema ships as /v2/); FCM HTTP v1 push per new `push: true` notice; rollback = git revert.
- Caching: manifest.json no-cache + ETag; collection files and media/<hash>.webp immutable 1 year; Brotli. Estimates at launch size: first download < 150 KB, no-change check ~1 KB.
- Accuracy: every guide/link has owner + reviewedAt ("Last checked"); stale-content.yml monthly issue (> 180 days unreviewed); link-check.yml weekly; "Report an error" pre-fills guide slug + app version; notices expire.
- Needs an app release: new screen types, new displayed fields, new survey question types, schema version bumps (Remote Config `min_app_version` forces updates).

## Roadmap and gates (estimate: ~12 weeks, one dev + part-time editor)
- Phase 0 (week 1): repos, Firebase (Blaze, budget alert), Play Console record, scaffold + CI, JSON Schemas + bundle build, content audit (system URLs, top 10 questions per topic, owner offices). Gate: schemas reviewed, CI green on both repos, 3 sample guides publish end to end.
- Phase 1 (weeks 2-6): read-only hub, Decap CMS + editor training, launch content (40 guides, 150 FAQs), Crashlytics, Baseline Profile, R8, accessibility pass, closed test with 30-50 students on low-end phones. Gate: cold start < 2 s on 2 GB phone, flight mode works, 8 of 10 scripted tasks.
- Phase 2 (weeks 7-8): notices, FCM, channels, permission after first notice view, publish.yml push step with dedupe, feedback buttons, public Play release. Gate: test notice reaches a phone < 5 min after merge; no duplicates on re-run.
- Phase 3 (weeks 9-12): core:auth with student-domain check, native survey renderer (single, multi, 1-5 rating, short text), Firestore rules (write-once per user per survey, no client reads of others, field validation), staff CSV export, Remote Config `surveys_enabled` + `min_app_version`. Gate: rules tests pass; pilot survey gets 100+ responses, no duplicates.
- Phase 4: bookmarks, notices widget, Tok Pisin, optional privacy-respecting usage counts, public web version of guides from the content repo.

## UI standards
Material 3, dynamic colour on Android 12+ with a fixed UPNG-inspired fallback, light and dark, 48 dp targets, sp text tested at 200%, TalkBack labels, skeletons only for uncached content, download < 8 MB.

## Assumptions
A1 students have Google Workspace email on one domain; A2 Android only; A3 ~90% on Android 11+, some much older; A4 data expensive (~K1.67/GB) and patchy; A5 same content for everyone, light topic targeting; A6 English only (schema can add `lang`); A7 one dev + one part-time editor; A8 UPNG systems are web-only, no public API; A9 Firebase cost near zero (US$10 budget alert).

## Open questions (default used until answered)
1. Official UPNG app or independent project? Default: unofficial, no crest, "unofficial" in listing and About, link to official sources.
2. Who owns the Firebase project, Play developer account and content repo long term? Default: a shared organisation account with at least two owners.
3. Exact student email domain for the sign-in check? UPNG's guide says `<studentID>@student.upng.ac.pg`; default: any Google account in development, blocked in release until confirmed.
4. Who are the content editors, and which offices own which topics? Default: student representatives; each office reviews its topic.
5. Should survey results be anonymous to staff? Default: key responses by a per-survey hash of the user id.
6. Any usage analytics? Default: none, Crashlytics only.
7. Do campuses need a campus selector? Default: no; campus is a topic and a push topic.
8. Does UPNG publish a notices feed we could import? Default: editors copy notices by hand; revisit after launch.

## Risks
Stale content (owners, review dates, reports); official URLs changing (weekly link check, fix without release); bus factor on accounts and keys (Q2, Play App Signing).

## Where the build differs from the plan
- Kotlin 2.4.21, not 2.5 (Hilt 2.61); compileSdk 37.1, not 37 (Compose 1.13).
- One app repo `upng-infoapp`, not `upng-hub-android`.
- No XxxNavigation.kt per feature: all NavKeys live in app/navigation/NavKeys.kt.
- OkHttp only (no Retrofit); no Coil yet.
- Push dedupe list is `pushed-notices.json` beside the manifest, not inside it.
- Sync after a push is a normal one-off job, not expedited.
