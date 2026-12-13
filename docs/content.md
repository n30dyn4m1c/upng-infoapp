# Content

All student-facing content (task groups, guides, FAQs, links, contacts, key dates, the checklist and surveys) is data, not code. The content team can change it without an app release.

## Who changes content (this phase)

UPNG staff do **not** publish into the app themselves yet (proposal section 4). Offices send changes to the content team and sign them off:

1. An office emails or sends a form to the content lead with the change.
2. A content editor edits `seed-content/` and runs `python3 scripts/build_seed.py`.
3. The change is reviewed by a second person. The description records who in the office signed it off, and when.
4. On merge, the bundle is rebuilt and published. Phones pick it up on their next sync.

`build_seed.py` prints guides that are past or near their `reviewDue` date. Send that list to the owning offices each week, and update `reviewedAt` (and `reviewDue`) when they confirm a guide is still accurate.

## Bundle format (schema version 1)

A bundle is a folder with a small manifest and one JSON array per collection:

```
manifest.json
topics.<hash>.json
guides.<hash>.json
faqs.<hash>.json
links.<hash>.json
surveys.<hash>.json
contacts.<hash>.json
dates.<hash>.json
checklist.<hash>.json
status.<hash>.json
troubleshooters.<hash>.json
synonyms.<hash>.json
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

Item fields are defined by the DTOs in `core/network/src/main/kotlin/app/upnghub/core/network/BundleDtos.kt`. Unknown fields and collections are ignored, so new optional fields don't break older apps. The `contacts`, `dates`, `checklist`, `status`, `troubleshooters` and `synonyms` collections and the new guide fields were added this way, without changing the schema version.

## Seed content (bundled in the APK)

The app ships a snapshot in `app/src/main/assets/seed/`, imported on first launch and whenever an app update brings a newer snapshot. Its source is `seed-content/`:

- `topics.json`: the task groups shown in Browse (for example "Wi-Fi and internet", "Student ID card").
- `guides/*.md`: one Markdown file per guide, with front matter:
  - `slug`, `topic` (task group), `title`, `summary`, `owner` (the office), `reviewedAt`
  - `inShort` (required, at most 300 characters): the answer shown first, in a gold card
  - `reviewDue`: when the owning office must re-check it. Students see a warning 30 days after this date
  - `links`, `contacts`: ids shown under "Forms and links" and "Who can help"
  - `keywords`: local terms and synonyms for search ("uis, portal, erp"). Indexed, never shown
  - `campuses` (`waigani`, `taurama`, `open-college`) and `students` (`new`, `continuing`, `postgraduate`): leave out for everyone
  - `related`, `popular`
- `faqs.json`, `surveys.json`: JSON arrays.
- `links.json`: systems and documents. `campuses` limits a link to some campuses (for example one Moodle site each). For documents, set `fileType` and `sizeBytes` so students see the download size first.
- `contacts.json`: the ICT Division, security and emergency services. `urgent: true` puts a contact on **Get help now**. Use `note` for caveats such as a number that is still being confirmed. Always set `source` and `reviewedAt`.
- `dates.json`: key dates from official notices (`start`, optional `end`, `detail`, `guide`, `source`). Dates within 21 days appear on Home under "Right now".
- `checklist.json`: the ICT setup checklist, in order, each step linking to a guide.
- `status.json`: one entry per system on the status strip: `id`, `name`, `campusScope` (empty for every campus), `status` (`operational`, `degraded`, `outage`, `maintenance` or `unknown`), `summary`, `updatedAt` (date or ISO instant), optional `relatedGuideSlug`, `source`, `order`. **Only the ICT Division sets a status.** Leave it `unknown` ("Not reported") rather than guess "operational". A problem status older than 3 days is shown as possibly out of date.
- `troubleshooters/*.json`: one decision tree per file: `id`, `title`, `summary`, `topic`, optional `serviceId` (a status id), `startNodeId`, `order`, `nodes`. Each node has `id`, `question`, optional `detail` and `options`. Each option has a `label` and exactly one target: `next` (another node), `guideSlug` (the fix is in a guide) or `escalate: {"issueCategory": "<topic or other>"}` (prepare a help request). Use only steps from verified guides; mark anything unconfirmed as "still being confirmed".
- `synonyms.json`: groups of words that mean the same thing for search (`id`, `terms`), including typos and Tok Pisin. A term may belong to only one group. The app indexes each group as a hidden tag in the FTS table; the web app expands queries with the same groups.

After editing, regenerate and commit the assets:

```bash
python3 scripts/build_seed.py
```

The script checks for duplicate ids, unknown topics, campuses and student types, broken references between guides, links, contacts, dates and the checklist, a missing or too-long `inShort`, bad dates, phone numbers that aren't digits, and non-HTTPS links. For troubleshooters it also checks that every option has exactly one valid target, every node can be reached, and no path loops; for status, the allowed values; for synonyms, that terms are lowercase and in one group only. It also fails if the compressed bundle is over its 300 KB budget. CI fails if the committed assets are out of date.

`python3 scripts/build_seed.py --audit-report [file.md]` validates the content and writes a Markdown sign-off checklist for the ICT Division instead of the assets.

## Sources and accuracy

The seed is drawn from UPNG's public pages (the Information & Communication Technology page, the student email activation guide, the Online Learning FAQ). Every guide shows its owning office, a "Checked" date and its review date. Task groups without verified information show a "Coming soon" state that links to the official website rather than guessing. Never add a phone number, date or amount that isn't on an official UPNG page or confirmed by the owning office. The national emergency numbers come from the Australian Government's Smartraveller service and are marked as being confirmed by UPNG Security.

## Later: staff self-publishing

When offices are ready to publish their own content, a headless CMS (Directus is recommended) can be put in front of the same pipeline. It writes the same bundle, so the apps don't change. See proposal section 4.5.
