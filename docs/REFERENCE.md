# Reference

## Official systems (from seed-content/links.json)
- Student Portal / ERP: https://uis.upng.ac.pg/
- Moodle: Waigani https://moodle.upng.ac.pg, Taurama (SMHS) https://smhs.upng.ac.pg, Open College https://ocmoodle.upng.ac.pg/login/index.php
- Student email (Google): `<studentID>@student.upng.ac.pg`, per UPNG's activation guide (PDF linked in seed). Not yet confirmed for a sign-in domain check.
- Announcements: https://www.upng.ac.pg/announcements ; main site https://www.upng.ac.pg/
- Seed also links: pay-and-register manual, online payment terms, privacy policy, online learning FAQ (PDFs/pages on upng.ac.pg).

## Topics (seed slugs)
getting-started, registration, fees, academic, library, ict, student-services, accommodation, campus-life, campuses-contacts. Campuses: Waigani, Taurama, Open College.

## Content rules
- Every guide shows "Last checked" (reviewedAt) and owner. Unverified topics show "Coming soon" with a link to the official site; don't guess.
- Notices should carry sourceUrl (the app is unofficial). Notice ids are stable and never reused. Bundle keeps notices from the last 180 days.
- build_seed.py rejects duplicate ids, unknown topics, broken related/loginGuide refs, non-HTTPS links, bad notice dates, categories, push topics.
- Notice categories: general, academic, registration, fees, exams, events, campus, app.

## Secrets and config (names only; none are in the repo)
- app/google-services.json (gitignored); CI secret suggested name GOOGLE_SERVICES_JSON
- FCM_SERVICE_ACCOUNT_JSON: secret in the future content repo, role "Firebase Cloud Messaging API Admin" only, rotate yearly
- GOOGLE_APPLICATION_CREDENTIALS: env var for push_notices.py (needs `pip install google-auth requests`)
- Signing keys / keystore.properties: outside the repo

## Plan assumptions
Android only; many low-end phones; data is expensive (about K1.67/GB); English only (schema can add `lang`); one developer plus one part-time editor; UPNG systems have no public API; Firebase costs near zero. Targets at launch: ~40 guides, 150 FAQs, 30 links; first download < 150 KB, no-change check ~1 KB; APK < 8 MB.

## Gate criteria (plan)
- Phase 1: cold start < 2 s on a 2 GB phone; works in flight mode; testers finish 8 of 10 tasks.
- Phase 2: test notice reaches a phone in < 5 min; no duplicate pushes on re-run.
- Phase 3: Firestore rules tests pass; pilot survey gets 100+ responses, no duplicates.

## Open questions
See docs/PLAN.md (open questions, with the default used until answered).

## Plan doc
https://claude.ai/artifact/4sCmz6MzSLahghRKZiovWH (condensed in docs/PLAN.md)
