# Content

All student-facing content (topics, guides, FAQs, links, surveys, notices) is data, not code. Editors can change it without an app release.

## Bundle format (schema version 1)

A bundle is a folder with a small manifest and one JSON array per collection:

```
manifest.json
topics.<hash>.json
guides.<hash>.json
faqs.<hash>.json
links.<hash>.json
surveys.<hash>.json
notices.<hash>.json
```

`manifest.json`:

```json
{
  "schemaVersion": 1,
  "builtAt": "2026-12-06T02:05:27Z",
  "minAppVersion": 1,
  "collections": {
    "guides": { "file": "guides.ee168ef87625.json", "hash": "ee168ef87625", "count": 9 }
  }
}
```

The app fetches `manifest.json` with `If-None-Match`, compares each collection's `hash` with the one stored on the phone, downloads only changed files, and replaces those tables in one Room transaction. Collection files are content-addressed, so hosting can cache them forever. A bundle with a higher `schemaVersion` or a `minAppVersion` above the installed app is skipped.

A bundle without a `notices` collection (built before phase 2) still syncs; the phone keeps the notices it has. Item fields are defined by the DTOs in `core/network/src/main/kotlin/app/upnghub/core/network/BundleDtos.kt`. Unknown fields are ignored, so new optional fields don't break older apps.

## Seed content (bundled in the APK)

The app ships a snapshot in `app/src/main/assets/seed/`, imported on first launch and whenever an app update brings a newer snapshot. Its source is `seed-content/`:

- `topics.json`, `faqs.json`, `links.json`, `surveys.json`, `notices.json`: JSON arrays. Notice fields are described in [notices-and-push.md](notices-and-push.md).
- `guides/*.md`: one Markdown file per guide, with front matter (`slug`, `topic`, `title`, `summary`, `owner`, `reviewedAt`, `related`, `popular`).

After editing, regenerate and commit the assets:

```bash
python3 scripts/build_seed.py
```

The script checks for duplicate ids, unknown topics, broken `related` and `loginGuide` references, non-HTTPS links, and notice dates, categories and push topics. CI fails if the committed assets are out of date.

## Sources and accuracy

The seed is drawn from UPNG's public pages (registration instructions, the student email activation guide). Every guide shows a "Last checked" date and its source. Topics without verified information show a "Coming soon" state that links to the official website rather than guessing.

## Next step: the content repository

The plan moves content to its own repository (`upng-hub-content`) with Decap CMS, JSON Schemas, and a GitHub Actions workflow that builds this same bundle format and deploys it to Firebase Hosting. `scripts/build_seed.py` is a minimal version of that build step.
