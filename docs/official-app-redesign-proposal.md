# UPNG Student App: Official Redesign Proposal

**Status:** Draft for stakeholder review · **Date:** 6 December 2026
**Scope:** Official University of Papua New Guinea student information app on Android, iOS and Web
**Out of scope for this phase:** chatbot or conversational AI of any kind

---

## 0. Executive overview

**What we are building.** One official, trusted place where a UPNG student can find out *what to do next* (register, pay fees, get results, log in to Moodle or email, find a timetable, get help) in under a minute, on a cheap phone, with little or no data. It sits alongside UPNG's systems (the UIS student portal, Moodle, Google-based student email, the library) and does not replace them. It is the front door and the map.

**The six decisions that shape everything else**

| # | Decision | Why |
|---|---|---|
| 1 | **Content first, accounts later.** Phase 1 needs no login. It ships accurate guides, a systems directory, contacts, key dates and urgent help, all offline. | Most student questions are "how do I…" and "who do I ask". Integrating with the UIS takes longer and depends on others. Value ships first, risk comes later. |
| 2 | **Task-based information architecture.** Organise around what students are trying to do ("Pay my fees", "I can't log in"), not around UPNG's org chart. Add one always-visible **Get help now** entry. | Students don't know which office owns their problem. Lower cognitive load, fewer wrong turns. |
| 3 | **Kotlin Multiplatform for logic and Compose Multiplatform for the Android and iOS UI. The web is a separate lightweight static site with a PWA, built from the same content bundle.** | Keeps the existing Kotlin investment. One codebase for sync, search and offline behaviour. The web stays tiny (under 50 KB first load), indexable and shareable. Compose for Web/Wasm would cost megabytes per visit. |
| 4 | **Content is maintained by the app's content team in a version-controlled content repository, built into immutable, versioned content bundles on a CDN.** Offices send changes and sign them off. They don't publish directly. **Staff self-publishing (a CMS) is deferred to a later phase.** | Fewest moving parts for launch. Every change is reviewed, attributed and can be rolled back through version control. No app release is needed for content changes. The same bundle format lets a CMS be added later without changing the apps. |
| 5 | **Every piece of content has an owner, a reviewer and an expiry.** Out-of-date content is flagged automatically, to staff first and then to students. | In a university app, stale information does more harm than missing information. Governance is built into the product, not left to policy documents. |
| 6 | **Formal brand, modern components.** Use the crest only where it signals authority (launch, header, About, official notices), always from approved master artwork. The palette is built on UPNG blue, gold and brown, with accessible tints for text. | Signals "this is official" and guards against fake apps, but keeps everyday screens light and readable. |

**What success looks like after the first full semester** (targets to confirm in Phase 0):

- A student finds the right guide or system in 3 taps or fewer, or with one search, for the top 20 tasks.
- Median data per session is **under 100 KB**. A full content refresh is under 300 KB compressed.
- Cold start is under 2 s on a 2 GB RAM Android device.
- At least 95% of published guides are inside their review window.
- Fewer than 5% of searches return no results. Zero-result terms are reviewed every week.
- Crash-free sessions are at least 99.5%.

**What we need from UPNG before build starts:** written authority to use the crest and name, named content owners for each topic, access to the publisher accounts (UPNG-owned Play and App Store accounts and a `upng.ac.pg` subdomain), and a named content lead who receives change requests from offices. See [section 7](#7-assumptions-open-questions-risks-and-confirmations).

---

## 1. Review of the existing (unofficial) app

The existing app ("Student Hub for UPNG") is a well-built Android-only phase-1 hub: Kotlin, Jetpack Compose, Room FTS4, Markdown guides, and manifest-based sync with ETags and content-addressed files. It is a strong technical starting point. It is not yet an official multi-platform product.

### Strengths to keep

| Strength | Keep or evolve |
|---|---|
| **Offline-first by design.** Seed content is bundled, so the app works on first launch with no signal. | Keep. Make it a non-negotiable principle on all platforms, the PWA included. |
| **Efficient sync.** A small manifest, per-collection hashes and content-addressed files that can be cached forever. Only changed collections download. | Keep the protocol. Add signing, per-item deltas for big collections, and a "Wi-Fi only" option. |
| **Content is data, not code.** Topics, guides, FAQs, links and surveys change without an app release. | Keep. For now the content team keeps editing Markdown and JSON in the repository. Staff self-publishing comes later, through a CMS (section 4). |
| **Trust signals.** Each guide shows its source, its owner and a "Last checked" date. Unverified topics show "Coming soon" and link to the official site instead of guessing. | Keep and strengthen with expiry rules, reviewer names and a "Report a problem" link. |
| **Safe link handling.** External systems open in Custom Tabs, never a WebView, so credentials are typed into the real site. | Keep, and add a domain allowlist and a "you are leaving the app" notice for non-UPNG domains. |
| **Clean modular architecture.** Core and feature modules, convention plugins, and pure Kotlin `core/model` and `core/network`. | Keep. The pure Kotlin modules move almost directly into a KMP `shared` module. |
| **Content validation in CI** (`build_seed.py`: duplicate ids, broken references, HTTPS only). | Keep and extend into the publish pipeline, using JSON Schema plus link checking. |

### Weaknesses

- **Android only.** There is no iOS app, and no web presence that can be shared as a link (on social media, WhatsApp or email) or found through Google.
- **The information architecture follows topics, not tasks.** "Registration and enrolment", "Fees and finance" and "Academic information" mirror office boundaries. A student with a goal such as "I need my transcript" has to guess the topic.
- **Guides are free-form Markdown.** That allows inconsistent structure, makes "In short" answers and step progress hard to show, and gives no structured fields for audience (campus, student type), forms, fees or contacts.
- **No time awareness.** The app can't tell a student "Registration closes in 5 days". There are no key dates and no notices yet.
- **The editing workflow is developer-only** (Git, JSON, a Python script). That is acceptable while a small content team owns all edits (this phase), but not once offices publish their own content. Decap CMS was planned, but it would make staff hold GitHub accounts, which is a barrier at UPNG.
- **Dynamic colour (Material You)** means the app looks different on every phone. That is fine for an unofficial tool but wrong for an official identity.
- **No feedback loop.** There is no "Was this helpful?", no content-gap analytics, and no clear way to report wrong information.

### Gaps for an official product

| Gap | Why it matters officially |
|---|---|
| Brand and authority | Students must be able to tell the official app from imitations. Phishing apps and pages that copy university portals are a real risk. |
| Governance | Content must have accountable owners, an approval trail and retention, because the app speaks for the university. |
| Notices and key dates | Official changes (deadlines, closures, disruptions) are the main reason students check for news. |
| Urgent help | Security, health, counselling and emergency contacts need to be one tap away and must work offline. |
| Audience targeting | Waigani, Taurama (medicine and health sciences) and Open College students follow different processes and use different Moodle sites. |
| Accessibility and plain language | An official service should meet WCAG 2.2 AA and be readable by students for whom English is a second or third language. |
| Distribution and ownership | The app must be published from UPNG-owned store accounts on a UPNG domain, with UPNG ICT able to maintain it long term. |

---

## 2. Information architecture, key flows and screen-level UX

### 2.1 UX principles (use these to settle design debates)

1. **Answer first, detail on demand.** Every screen leads with the shortest correct answer. Steps, exceptions and background come after, or are collapsed.
2. **One screen, one job.** No dashboards of everything. Home answers "what matters now", and a guide answers one task.
3. **Never strand the student.** Every guide ends with a next step: the system to open, the office to contact, or a related task.
4. **Cost is visible.** Anything that uses data shows its size first (a PDF, an image, an external site).
5. **Works offline or says so plainly.** No spinners that never end. Cached content always shows, with an "Updated 3 days ago" line.
6. **Official means accurate.** Every piece of content shows its owner and when it was last checked. Out-of-date content warns the reader.
7. **Plain English.** Aim for a Year 8 to 10 reading level, short sentences, and system names explained the first time they appear ("UIS, the Student Portal").

### 2.2 Information architecture

**Bottom navigation (4 tabs on mobile, a left rail on tablet and desktop web):**

```
┌─────────┬──────────┬──────────┬─────────┐
│  Home   │  Browse  │ Notices  │  Saved  │
└─────────┴──────────┴──────────┴─────────┘
  Search sits at the top of Home and Browse, not in its own tab.
  "Get help now" sits on Home and in the top bar on every screen.
  Settings and About open from the top-right menu on Home.
```

In Phase 1, before notices exist, the third tab is **Dates** (key dates and the academic calendar). It becomes **Notices** in Phase 2, and key dates move inside it as a filter.

**Browse is organised by student goal (task groups), then by tasks:**

| Task group | Tasks (each is a guide, decision helper or directory) |
|---|---|
| **Start and enrol** | New student checklist · Accept your offer · Pay compulsory fees · Register for courses · Student ID card · Orientation · Change or add courses · Defer or withdraw |
| **Money** | Fee amounts and deadlines · How to pay (BSP Pay and other options) · Sponsors and scholarships (government schemes, company sponsors) · Refunds · Fee clearance and holds |
| **Study** | Moodle (the right site for your campus) · Timetables · Exams and exam rules · Results · Transcripts and academic records · Special consideration · Academic integrity · Graduation |
| **Accounts and tech** | Student email · Student Portal (UIS) login · Password resets · Campus Wi-Fi · Staying safe online · "I can't log in" helper |
| **Library** | Borrowing · Opening hours · E-resources and off-campus access · Study spaces |
| **Wellbeing and support** | Health clinic · Counselling · Disability support · Student welfare · Chaplaincy · Careers · Complaints and appeals |
| **Campus life** | Accommodation · Safety and security · Transport · Food · Clubs and the Student Representative Council · Events |
| **Places and contacts** | Office directory (hours, phone, email, location) · Campuses (Waigani, Taurama, Open College centres) · Maps (later phase) |

Two cross-cutting directories are reachable from Browse and from search:

- **Systems** (UIS, Moodle sites, email, library catalogue, website, announcements), each with "Open", "How to log in" and "Can't log in?".
- **Contacts**: one card per office, with hours, phone (tap to call), email and location.

**Why task groups and not topics:** card-sorting at other universities consistently shows that students sort by goal ("money", "study") rather than by administrative unit. Phase 0 includes a short tree test with UPNG students to validate the labels above before they are frozen.

### 2.3 Personalisation without login (Phase 1)

A skippable **two-question setup** runs on first launch:

1. *Which campus or programme are you in?* Waigani · Taurama (medicine and health sciences) · Open College (with centre) · Not sure
2. *Are you…?* A new student · A continuing student · A postgraduate student · Thinking of applying

The answers are stored **only on the device** and can be changed in Settings. They:

- choose the right Moodle site for the Home systems grid
- filter or rank guides, FAQs and notices by audience
- show the new-student checklist to new students only.

Content written for everyone shows to everyone. Audience filtering only removes what clearly doesn't apply, and the student can switch to "Show everything" at any time.

### 2.4 Key user flows

**Flow A: New student, first week** (the highest-stakes journey)

```
Install (≤ 10 MB) → Launch (works offline) → 2-question setup → Home
  └ "New student checklist" card (progress 0/8)
       1. Activate student email      → guide → [Open email] → back → ✓ mark done
       2. Log in to the Student Portal → guide → [Open UIS]   → ✓
       3. Pay compulsory fees          → guide (amount table, deadline from Key dates) → [Open UIS] → ✓
       4. Register for courses         → guide → [Open UIS] → ✓
       5. Get your ID card             → guide (office card: hours, location) → ✓
       6. Find your Moodle site        → auto-chosen from campus → ✓
       7. Save emergency contacts      → Get help now → ✓
       8. Find your timetable          → guide + PDF (size shown) → ✓
```

- Checklist progress is stored on the device. A step can be ticked even if the student did it another way.
- Order matters (fees before registration). Steps show "Do this after step 3" rather than locking.

**Flow B: Pay fees and register (continuing student, registration season)**

```
Home → "Right now" card: "Registration for Semester 1 is open · fees due 14 Feb"
     → Guide "Pay fees and register"
        In short: "Pay in the Student Portal with BSP Pay, then register your courses. Fees first."
        You'll need: Student ID · UIS password · BSP account with K___
        Steps 1–4, each with the system button inline
        Common problems (collapsed): payment not showing · wrong amount · sponsor-paid fees
        Who to help: Finance office card · Registrar card
```

- Opening UIS uses a Custom Tab or Safari View Controller. Coming back to the app returns the student to the same step.
- If the student is offline, the button reads "You're offline. UIS needs internet." The guide stays readable.

**Flow C: Results and transcripts (decision helper)**

```
Search "transcript"  or  Browse → Study → Transcripts and academic records
  → "What do you need?"
     ○ See my semester results          → guide: where results appear, when they're released
     ○ An official transcript           → guide: fee, form (PDF 220 KB), processing time, collection or delivery
     ○ A completion or enrolment letter → guide
     ○ My result looks wrong            → guide: review or appeal process and deadlines
```

The **decision helper** is a structured content type (section 4): at most 2 levels and at most 5 options per level, with every leaf a guide. It replaces long "if…then" paragraphs.

**Flow D: "I can't log in" (Moodle, email, UIS)**

```
Systems grid → Moodle → [Can't log in?]
  → Which one?  Wrong password · Account not activated · Course not showing · Site won't load
     → short fix steps → still stuck? → ICT Help Desk card (hours, phone, email, walk-in location)
```

- "Site won't load" checks whether the device has any connection and says so in plain words ("Your phone has no internet" or "The Moodle site may be down. Check Notices").
- Phase 2: a system status message added to the content ("Moodle maintenance Sat 8 am to 12 pm") appears on the system tile.

**Flow E: Get help now (urgent, fully offline)**

```
Any screen → "Get help now" (top bar) →
  Campus security (24h)  [Call]
  Emergency services      [Call]
  Health clinic           [Call] hours · location
  Counselling             [Call] [Email] hours
  Report harassment or a safety concern → guide + contact
```

- The page is designed for stress: large tap targets, no search needed, and no animation.
- It always works offline and is always part of the bundled seed content.
- Numbers are checked every month. This content type has the shortest review window (30 days).

**Flow F: Timetable or library hours (quick lookup)**

```
Search "timetable" → top result: "Timetables" guide
  → "In short: timetables are published per school as PDFs on the UPNG website."
  → School of Business: PDF · 340 KB · updated 2 Feb  [Download]  [Save for offline]
```

A saved PDF lives in **Saved**. When a newer version is published, Saved shows "Updated version available".

### 2.5 Screen-level recommendations

**Home**

| Region | Content | Rules |
|---|---|---|
| Header | Small crest with the wordmark "University of Papua New Guinea", a Settings menu, and Get help now | The crest appears here and nowhere else on everyday screens |
| Search | "Search guides, offices and systems" | Works offline. Suggests the top tasks before the student types |
| Right now (0–2 cards) | Time-based cards from Key dates or Notices, such as "Registration closes in 5 days" | Shown only when something is time-critical. Never filler |
| Your systems | 4 tiles (UIS, Moodle for your campus, Email, Library) plus "All systems" | Each tile opens the system. A long press, or the ⓘ icon, opens "How to log in" |
| Checklist (new students) | Progress card | Hidden once complete or dismissed |
| Popular right now | 4 to 6 tasks | Set in the content by the content team each season, not calculated by an algorithm (predictable and official) |
| Footer line | "Content updated 2 days ago · Check for updates" | Builds trust in offline content |

**Browse**: task-group cards (icon, title, a 1-line summary) → task list → guide. Two levels at most before content appears. Systems and Contacts are pinned at the top.

**Guide (structured template)**

```
Title                                   [Save] [Share]
Applies to: All students · Waigani / Open College
┌ In short ─────────────────────────────────────────┐
│ One- to three-sentence answer. Key number or date. │
└────────────────────────────────────────────────────┘
You'll need          (bulleted, optional)
Steps                (numbered; system buttons inline; each step ≤ 2 sentences)
Important / Tip      (callouts, sparingly)
Common problems      (collapsed accordions)
Forms and documents  (name · type · size · [Download])
Who can help         (contact card)
Related              (≤ 3 tasks)
───────────────────────────────────────────────────
Source: Registrar's Office · Checked 6 Dec 2026 · Review due Jun 2027
Report a problem          ("Was this helpful?" votes come in Phase 2)
```

**Freshness states** (computed from the content's `reviewDueAt` field):

| State | Student sees |
|---|---|
| Within the review window | "Checked 6 Dec 2026" |
| Past due by less than 30 days | No change for students. The build lists it in the weekly overdue report for the content lead |
| Past due by 30 days or more | Amber note: "This page may be out of date. Check with {office} or the official notice." |
| Withdrawn | Removed at the next sync. A slug that was bookmarked shows "This page was removed on {date}" with a link to the topic |

**FAQs** are short answers attached to tasks and shown inside guides and topic pages, not mainly as a separate list. A searchable "All FAQs" list remains under Browse, with task-group filter chips.

**Search**

- Uses on-device FTS on all platforms (SQLite FTS on mobile, a prebuilt index on the web) and works offline.
- **Synonyms and local terms** are maintained in the content repository. For example: "uis, portal, erp"; "fees, school fees, payment, bsp"; "results, grades, marks"; "moodle, elearning, online class". Common misspellings are covered too.
- Results are grouped by type (Tasks, Offices, Systems, FAQs) with a matched snippet.
- A zero-result search shows the top tasks plus a "Tell us what you were looking for" link (Phase 2). Zero-result terms are logged without any user identifiers.

**Notices (Phase 2)**

- Each card shows the issuing office, the date, an **"Official notice"** badge and an expiry. Priority is Urgent, Important or General.
- Filters: My campus · All · by office.
- Each notice links to the original PDF or web post on `upng.ac.pg` wherever one exists.

**Saved**: saved guides, downloaded PDFs (with sizes and a "Delete to free space" option), checklist progress, and favourite contacts.

**Settings**: campus and student type · Data saver (on by default when the phone reports a metered connection) · Updates over Wi-Fi only · Text size preview · Language (Phase 2) · Notifications (Phase 2) · Content status and check for updates · Report a problem · Privacy · About (crest, motto, version, licences).

### 2.6 Low-data and connectivity behaviour (all platforms)

| Situation | Behaviour |
|---|---|
| First launch, no signal | Bundled seed content works fully, including search and Get help now |
| Background sync | Fetch the manifest (under 2 KB, `If-None-Match`). Download only changed collections, gzip or Brotli compressed. At most every 12 h, and Wi-Fi only if the student chooses |
| Manual "Check for updates" | Always available. Shows the bytes downloaded ("Updated · 18 KB") |
| Images | None in core content by default. Optional images load only when tapped while Data saver is on, and are served as WebP or AVIF with sizes declared |
| PDFs and external sites | Size and destination are shown before opening. Over 1 MB on mobile data, the app asks first |
| Flaky connection | Requests time out after 15 s. Downloads resume (HTTP range requests). A failed sync never deletes existing content |
| Offline indicator | A quiet banner reading "Offline · showing content from 3 Dec" instead of error dialogs |

---

## 3. Multi-platform technical approach

### 3.1 Recommendation

```
                    ┌──────────────── Content pipeline ───────────────┐
 Content team    →  │ Content repo → validate → build bundle → sign → │ → CDN (app.upng.ac.pg)
                    └───────────────┬─────────────────────────────────┘      │        │
                                    │ same bundle                            │        │
          ┌─────────────────────────┴───────────┐                            │        │
          ▼                                     ▼                            ▼        ▼
  KMP "shared" module                   Static web build             manifest.json   web pages
  (models, sync, DB, search,            (Astro → HTML + PWA,         + content files  + search index
   freshness, audience rules)            Pagefind search index)
     │                 │
 Android app        iOS app
 (Compose MP)       (Compose MP + native shell)
```

| Layer | Choice | Rationale |
|---|---|---|
| Shared logic | **Kotlin Multiplatform** `shared` module: models, bundle client (Ktor), sync engine, signature check, database, search, freshness and audience rules, checklist state, settings (DataStore KMP) | Moves the existing pure Kotlin modules across nearly unchanged. Sync and offline logic is the hardest to get right, so it is written once |
| Mobile UI | **Compose Multiplatform** for Android and iOS, with native integrations: Custom Tabs and `SFSafariViewController`, share sheet, tap-to-call, universal links and App Links, and later notifications | One UI codebase for a small team. Compose on iOS is stable. iOS behaviours (swipe back, Dynamic Type, VoiceOver) need explicit QA and platform-specific tweaks |
| Database | **Room KMP** with FTS4 (already in use), or **SQLDelight** if a Phase 1 spike finds FTS gaps on iOS | Both wrap SQLite. Check FTS and Dynamic Type sizing on iOS in week 1 of build |
| Web | **Static site (Astro or Eleventy) generated from the same bundle**, **Pagefind** for chunked client-side search, a **Workbox** service worker for offline and "Save for offline", installable as a PWA | First load under 50 KB, no app framework runtime, readable on any browser including old Android browsers and Opera Mini–style proxies. Every guide gets a real URL that can be shared, and Google can index it |
| Why not Compose for Web (Wasm) | Rejected for students | Multi-megabyte runtime downloads, weak SEO and text selection, and poor performance on low-end devices |
| Why not Flutter or React Native | Rejected for now | Would throw away the working Kotlin core, and neither improves the web story enough to justify a rewrite |
| Backend | **No custom backend in Phase 1.** Content repository plus build pipeline plus static CDN | The least moving parts and the cheapest to run. Phase 2 adds a small push service. Phase 3 adds an auth and integration API |

### 3.2 Repository structure

Recommendation: one monorepo, owned by a UPNG GitHub or GitLab organisation.

```
upng-app/
  content-schema/     JSON Schemas (source of truth) → generates Kotlin + TypeScript types
  shared/             KMP: model, data, sync, search, domain
  androidApp/
  iosApp/             Xcode project hosting the Compose UI
  web/                Astro site consuming the bundle
  pipeline/           validate, build bundle, sign, link-check, publish (GitHub Actions)
  design-tokens/      tokens.json → Compose theme, CSS variables
  brand-assets/       NOT open source: crest artwork, restricted (see §5.1)
```

The **content schema is the contract.** Kotlin data classes and TypeScript types are generated from it, and a contract test fails the build if the apps or the web can't parse the latest bundle.

### 3.3 Content delivery and sync (evolving the existing protocol)

- **Keep:** the manifest with per-collection hashes, content-addressed immutable files, ETags, and the `schemaVersion` and `minAppVersion` gates.
- **Add:**
  - **Signed manifests.** An Ed25519 signature is checked against a public key built into the app. A hijacked DNS record or CDN can then never push fake "official" content.
  - **Per-item deltas** for large collections (guides, notices). The manifest lists item ids with hashes, and the client fetches only changed items, batched into one request per sync.
  - **Tombstones** for withdrawn items, so stale content disappears from phones.
  - **Brotli compression** on the CDN, falling back to gzip.
  - **Audience-neutral bundles.** All content goes to every device and filtering happens on the device. This keeps the CDN cacheable and reveals nothing about the student.
  - **A size budget enforced in CI:** the full compressed bundle must stay under 300 KB, or the build fails until someone reviews it.

### 3.4 Performance on low-end devices

| Target | Budget |
|---|---|
| Android download size | ≤ 10 MB (App Bundle with R8, no bundled images other than the crest in vector or WebP form) |
| Cold start (2 GB RAM, Android 9 or later) | ≤ 2 s to an interactive Home screen. Baseline Profiles are required (outstanding from the existing plan) |
| Frame rate | No jank on lists of 200 items. Use lazy lists and avoid heavy shadows and blur |
| Memory | ≤ 150 MB peak |
| iOS | iOS 16 or later. Test on the oldest supported iPhone in use locally |
| Web | Lighthouse performance ≥ 95 on a "Moto G Power on slow 4G" profile. JS ≤ 30 KB, excluding the search index, which loads on demand |

Set up a **device lab** of 4–6 phones that match what UPNG students actually use. A Phase 0 survey decides the list (expect low-cost Android phones with 2–3 GB RAM running Android 9–12, plus some iPhones). Test the release candidate on these phones every sprint, not only on emulators.

### 3.5 Platform services

| Concern | Approach |
|---|---|
| Analytics | Privacy-first and aggregate only: screen views, search terms, zero-result terms, sync size. No advertising IDs and no cross-app tracking. Opt-out in Settings. A self-hosted option (for example Matomo, or the CMS's own event store) is preferred over ad-tech SDKs |
| Crash reporting | Crashlytics (already wired as optional) or Sentry. Strip personal data |
| Push (Phase 2) | FCM plus APNs through a small service. Topics by campus and audience. Web Push for installed PWAs. Notices are added to the content and pushed only after approval, and urgent pushes need a second approver |
| Deep links | `https://app.upng.ac.pg/guides/{slug}` serves as the web page, the Android App Link and the iOS Universal Link. One link works everywhere |
| Distribution | Google Play and App Store under **UPNG-owned organisation accounts** (the publisher name must be the university). Also publish a verified APK, with a checksum, on `upng.ac.pg` for students who install by sharing between phones |
| Security | Links outside the allowlist get a "You are leaving the UPNG app" notice. No credentials are ever typed into the app in Phase 1. Write access to the content repository use SSO with two-factor authentication. Dependency scanning runs in CI |
| Accessibility | WCAG 2.2 AA: text scales to 200%, 48 dp minimum targets, full TalkBack and VoiceOver labels, no colour-only meaning, and reduced motion is respected |

---

## 4. Content model and update workflow

### 4.1 Principles

- **Offices own the facts, the content team owns the words.** In this phase, UPNG staff do **not** publish into the app themselves. Each office sends changes to a small central content team and signs them off. The content team writes, validates and publishes.
- **Structured over free-form.** Content uses labelled fields ("In short", "You'll need", "Who can help") plus a short Markdown body. The app decides the layout, so every guide reads the same way.
- **Single source of truth.** One content repository feeds the Android app, the iOS app and the website. No copying.
- **Every item has an owner, a sign-off and an expiry.**
- **Nothing publishes without a second person.** A second member of the content team reviews every change, and the owning office's sign-off is recorded with it.
- **Every published version is kept**, both in version-control history and as an archived immutable bundle.

### 4.2 Content types

| Type | Key fields | Notes |
|---|---|---|
| **Task group** | title, icon, summary, order | About 8 groups, rarely changed (central team only) |
| **Guide** (task) | slug, title, task group, **in short** (≤ 300 characters), you'll need [ ], steps [ {text, system link?} ], callouts [ {type, text} ], common problems [ {question, answer} ], documents [ ], contacts [ ], related [ ], **audience** {campus[ ], studentType[ ]}, **owner unit**, **reviewer**, reviewedAt, **reviewDueAt**, sources [ {title, url} ], keywords [ ], status | The core type. Rich text is limited to bold, links and lists, with no arbitrary HTML |
| **Decision helper** | question, options [ {label, → guide or helper} ], max depth 2 | For "What do you need?" journeys |
| **FAQ** | question, answer (short rich text), task links [ ], audience, owner, reviewDueAt | Shown inside guides and in a list |
| **System** | name, url, description, logo or icon, login guide, troubleshooter, **audience** (for example a Moodle site per campus), status {normal, degraded, maintenance, message, until} | Status can be edited by ICT without full review (low risk, time-critical), with every change logged |
| **Office / contact** | name, unit, phone[ ], email, location text, map pin (later), hours {weekly pattern, exceptions}, walk-in notes | The office "open now" state is computed on the device from the hours |
| **Urgent contact** | label, number, availability, order | **30-day review window.** Always included in the seed |
| **Key date** | title, start, end, audience, related guide, source | Feeds the Home "Right now" cards and the Dates tab |
| **Notice** (Phase 2) | title, body (short), issuing office, priority, audience, publishAt, **expiresAt**, source document, push? | Urgent notices need two approvers |
| **Document** | title, file (or official URL), type, **size (computed automatically)**, version date, owner | Hosted on the CDN or linked to `upng.ac.pg`. Sizes are always shown |
| **Synonym set** | terms [ ] | Maintained by the central content team using the zero-result report |
| **Unit** | name, editors[ ], reviewers[ ] | Drives permissions and nagging |

### 4.3 Roles (this phase)

| Role | Who | Does |
|---|---|---|
| **Office owner** | Head of each office or a named delegate (for example the Registrar's Office, Finance, ICT, the Library, Student Services, Uniforce Security) | Sends new information and corrections. Signs off changes to their own items (by email or a short form). Re-confirms items when their review date comes up |
| **Content lead** | A named UPNG staff member (Marketing and Public Relations or the Registrar's Office, to be confirmed) | Receives requests, sets priorities, checks plain language, and approves what goes live |
| **Content editor** | 1–2 people in the app team | Edits the Markdown and JSON in the content repository, runs validation, and opens a change for review |
| **Reviewer** | A second content editor or the content lead | Reviews every change before it merges. Checks the office sign-off is recorded |
| **Admin** | The app team plus UPNG ICT | Hosting, signing keys, the build pipeline and rollbacks |

### 4.4 Workflow

```
Office request (email / form) ─▶ Content editor drafts the change in the content repository
      ▲                                    │  validation runs automatically (schema, links, references, size)
      │ questions                          ▼
      └──────────────────── Office owner signs off ─▶ Reviewer approves and merges
                                                            │
                                    Pipeline: build bundle → sign → deploy to CDN → archive (immutable, dated)
                                            → phones pick it up on the next sync (≤ 12 h, or on demand)
```

- **Turnaround targets:** urgent contact or safety changes the same working day. Corrections within 2 working days. New guides within 5 working days.
- **Recording sign-off.** Every guide keeps `owner` and `reviewedAt` in its front matter. The change description names who signed it off and when, so the version history is the audit trail.
- **Preview before publishing.** Each change builds a preview APK and preview web pages that the office owner can check on a phone before sign-off.
- **Rollback.** Revert the change and republish, or re-point the CDN manifest to any archived bundle. Phones move back on their next sync.
- **Validation blocks publishing when:** a required field is missing, "In short" is over its limit, a link is not HTTPS, a reference is broken, a review date is in the past, or the bundle is over its size budget.
- **Overdue report.** The build prints items that are near or past their review date. The content lead emails the owning offices each week and records each "still accurate" confirmation by updating `reviewedAt`.
- **Student feedback.** "Report a problem" in the app sends an email to the content team, which routes it to the owning office.

### 4.5 Later: staff self-publishing (deferred)

Staff self-publishing is **out of scope for this phase**. When the content team becomes a bottleneck, or offices are ready to own their own pages, add a headless CMS in front of the same pipeline:

- **Recommended then: Directus** (open source, self-hostable or Directus Cloud). It has custom content types with validation, roles and revision history, an activity log, approval "flows", and Google Workspace sign-in for staff.
- **Alternatives:** Strapi (review workflows are a paid feature), Payload CMS, or Sanity or Contentful as SaaS (per-seat costs, data offshore). Git-based CMSs that need GitHub accounts are not recommended for staff.
- **Roles to add then:** contributor (office staff), unit reviewer, central editor, emergency publisher (urgent notices with a co-approver), and an ICT status editor.
- **Nothing in the apps changes.** The CMS writes the same signed bundle the content repository builds today, so moving to it is a back-office change only.

### 4.6 Writing standards (a one-page style guide for the content team)

- Write the "In short" answer as if replying to a text message: what to do and the key date or amount.
- Write steps as one action per step, starting with a verb ("Log in to UIS").
- Name the system and the button exactly as students will see them.
- Write dates as "14 Feb 2027" and money as "K1,250.00".
- Don't paste PDF text into guides. Summarise it and attach the PDF.
- Don't write "see the notice board". Link the notice or say where it is.
- Give each guide one owner. If two offices are involved, one owns the guide and the other is listed under "Who can help".

### 4.7 Migrating the existing content

The existing 9 guides, FAQs and links are mapped into the new types by script (front matter becomes fields, and Markdown sections are split into steps and callouts where the headings allow). The content lead then reviews them, and owning offices sign them off again before launch. Nothing migrates as "official" without a UPNG reviewer's sign-off.

---

## 5. Visual identity guidance

### 5.1 Crest usage

**About the crest.** It brings together a **cowrie shell** (Papua New Guinea and the sciences), an **open book** (learning, especially Arts and Law) and **waves** (the surrounding sea). It is the university's mark of authority and should be treated as such.

**Rules**

1. **Use only approved master artwork** supplied by UPNG, in SVG or PDF vector form plus approved raster exports. Never redraw, trace, recolour, crop, rotate, outline, add effects to, or animate the crest.
2. **Approved versions only:** full colour on white or light backgrounds, and a single-colour or reversed version for dark backgrounds, if UPNG has one. If no reversed version exists, place the full-colour crest on a white panel and do not invent one.
3. **Clear space** on all sides of at least 25% of the crest's height (or the margin set in UPNG's brand guidelines, which takes precedence).
4. **Minimum size** is 40 dp, or 40 px on the web, in height for the full crest. Below that its detail becomes illegible, so use the wordmark alone.
5. **Where it appears:**
   - the launch screen (crest, centred, on white)
   - the Home header (small, with the wordmark)
   - About
   - the "Official notice" badge on notices (a tiny version, or a simplified "UPNG" seal device if approved)
   - the store listings
   - the website header and favicon (favicon only if a simplified mark is approved).
6. **Where it does not appear:** as a watermark or background pattern, on every screen, inside illustrations, in loading animations, or next to third-party logos in a way that suggests endorsement.
7. **App icon.** A full crest is unreadable at 48 px. Options, in order of preference:
   - a simplified icon mark derived from the crest, approved by UPNG
   - the crest on a white rounded tile at maximum safe size
   - "UPNG" lettering in brand blue.

   Each option needs explicit approval, so prepare all three for stakeholders.
8. **Motto: "Premier University of PNG and the Pacific".** Show it in exactly this wording (no abbreviation, paraphrase or translation) in three places: under the wordmark on the launch screen, on About, and as the subtitle of the store listings and the website's footer. Set it in the body sans-serif, in `text.muted` or brown, at Small size (14 sp). It sits below the crest and wordmark and never above them. Don't put it on everyday screens, inside notices, or in marketing-style headlines. When it appears next to the crest, it follows the same clear-space rule.

**Licensing and usage caveats**

- The crest and the name "University of Papua New Guinea" are the university's intellectual property. Their use in the app needs **written authorisation** from the appropriate office (likely the Vice-Chancellor's Office, the Registrar or Marketing and Public Relations, to be confirmed). Keep that authorisation on file. App stores may ask for it.
- Find out whether the crest is registered with the Intellectual Property Office of PNG (IPOPNG). Registration strengthens takedown requests against fake apps.
- **Keep the brand assets out of the open-source licence.** If the code is open source, the crest files sit in a restricted `brand-assets/` area under "All rights reserved, University of Papua New Guinea", with a NOTICE file. Forks must replace them. CI builds of forks run without the brand assets (as the current app already does for Firebase).
- Apple (Guideline 5.2) and Google (impersonation policy) need the **developer account holder to be UPNG**, or a vendor with documented authority. Publish under UPNG's own accounts from day one.
- Arrange how the existing unofficial "Student Hub for UPNG" will be retired or redirected, so two similar apps don't confuse students.

### 5.2 Colour

The official reference colours are **#F9A44D** (tan-gold), **#60A6D9** (blue) and **#70450C** (dark brown), plus white and the institutional blues and golds. Exact brand values still need confirming against UPNG's brand guidelines.

**Accessibility facts that drive the rules** (WCAG contrast ratios):

| Pair | Ratio | Verdict |
|---|---|---|
| Gold #F9A44D on white | 2.0 : 1 | ✗ Never for text or icons on white |
| Blue #60A6D9 on white | 2.6 : 1 | ✗ Never for text on white |
| Brown #70450C on white | 8.3 : 1 | ✓ Text and headings |
| Dark text #1C1B1A on gold #F9A44D | 8.6 : 1 | ✓ Gold works as a background behind dark text |
| Dark text #1C1B1A on blue #60A6D9 | 6.5 : 1 | ✓ |
| Navy #0E3A5C on white | 11.8 : 1 | ✓ Primary actions |
| Blue 700 #1F5F8F on white | 6.8 : 1 | ✓ Links and secondary actions |

**Design tokens (proposed; confirm the derived values with UPNG)**

| Token | Light | Dark | Use |
|---|---|---|---|
| `brand.navy` (primary) | #0E3A5C | #60A6D9 | Primary buttons, the top bar, active nav |
| `brand.blue` | #60A6D9 | #60A6D9 | Accents, illustrations, selected chips (with dark text) |
| `brand.blue.700` (link) | #1F5F8F | #8CC2E8 | Links, secondary buttons |
| `brand.gold` | #F9A44D | #F9A44D | Highlights: the "Right now" card bar, checklist progress, the "Official" badge ground (dark text on top) |
| `brand.gold.50` | #FEF1E1 | #3A2A14 | Callout backgrounds ("Important") |
| `brand.brown` | #70450C | #E3B57A | Headings in guides, "In short" card titles, the formal accent |
| `surface` | #FFFFFF | #121416 | Background |
| `surface.warm` | #FBF8F3 | #1A1C1E | Cards, section backgrounds |
| `text` | #1C1B1A | #ECE7E1 | Body text |
| `text.muted` | #5B5650 | #B5AEA6 | Metadata (dates, sources) |
| `status.danger`, `success`, `warning` | Standard accessible red, green and amber, separate from the brand colours | | Errors, offline state, out-of-date notes |

**Application rules**

- About 70% of every screen is white or warm white, 20% navy and brown text, and 10% gold and blue accents. Gold is precious. Using it sparingly keeps it meaningful ("this is important now").
- **Turn off dynamic colour (Material You).** The official palette must look the same on every device.
- Never rely on colour alone. Status always has an icon and a label too.
- All colour tokens live in `design-tokens/tokens.json` and generate the Compose theme and the CSS variables, with no hard-coded hex values in feature code.

### 5.3 Typography

- **Body and UI text: the platform system fonts** (Roboto on Android, SF Pro on iOS, the system font stack on the web). They cost nothing to download, render crisply on low-resolution screens, support Dynamic Type and font scaling, and are familiar to read.
- **Display headings only: one formal serif**, to echo institutional formality. Recommended: **Source Serif 4** (SIL Open Font Licence), subset to Latin and two weights, about 40 KB in the apps and a woff2 subset of about 20 KB on the web, cached forever. If UPNG's brand guidelines name an official typeface and its licence allows app and web embedding, use that instead.
- **Scale (mobile):** Display 28/34 serif · Title 22/28 serif · Heading 18/24 sans semibold · Body 16/24 · Small 14/20 · Caption 12/16 (metadata only). Body is never below 16 sp.
- Text is left-aligned only and never justified. Line length is at most 70 characters on the web.
- **Numbers that matter** (amounts, dates, deadlines) are set in semibold, with tabular figures in tables.

### 5.4 Component patterns

| Component | Spec |
|---|---|
| **Top bar** | White, a small crest (Home only) and the wordmark, and a navy "Get help now" text button. Other screens show a back arrow and title |
| **Search field** | Full-width, 48 dp, rounded 12 dp, warm-white fill, placeholder "Search guides, offices and systems" |
| **Right-now card** | Warm-white card with a 4 dp gold left bar: title in semibold, a countdown or date, and a single action |
| **System tile** | 2×2 grid, an icon in a navy circle, the name, and an optional status dot with a label ("Maintenance today") |
| **Task row** | Icon, title, one-line summary and chevron. 64 dp minimum height |
| **"In short" card** | gold.50 background, brown title "In short", body 16 sp. The most important element on a guide |
| **Steps** | Navy numbered circles. Step text plus an optional inline outlined button "Open Student Portal ↗" (the ↗ means it leaves the app) |
| **Callout** | Important (gold.50 with an icon), Warning (amber), Tip (blue tint). At most 2 per guide |
| **Contact card** | Office name, an "Open now" or "Closed · opens 8:00" label, and Call, Email and Directions actions as 48 dp buttons |
| **Document chip** | "PDF · 340 KB · 2 Feb 2027" with Download and Save offline |
| **Freshness line** | Muted metadata: "Registrar's Office · Checked 6 Dec 2026". It turns into an amber banner when out of date |
| **Official notice badge** | A small gold-ground pill reading "Official notice", with the issuing office |
| **Offline banner** | A slim neutral bar: "Offline · showing content from 3 Dec". Never red, because being offline is normal |
| **Empty states** | Plain sentences and one action. No large illustrations, to save data and space |
| **Motif** | An optional, very subtle wave line drawn from the waves in the crest (an inline SVG under 1 KB), used only as a header divider on Home and the website. **Get UPNG's approval** before using crest elements as decoration. If it is not approved, use plain dividers |

The tone is formal in identity (crest, serif headings, navy) and friendly in content (plain words, warm surfaces, direct "you" voice). No mascots, no slang and no emoji in official content.

---

## 6. Phased roadmap

Durations assume a core team of: a product owner (UPNG), a product designer, 2 Kotlin Multiplatform engineers, 1 web and pipeline engineer, a QA engineer (part-time), a content lead (UPNG), and unit editors. Dates should be planned backwards from the **next academic year's registration period**, because that is when students need the app most.

| Phase | Duration | Focus | Exit criteria |
|---|---|---|---|
| **0. Discovery and governance** | 6–8 weeks | **Governance:** written brand authority; named owners for each content area; store accounts and domain; content lead named. **Research:** survey of students' devices, data plans and needs (target 300+ responses across Waigani, Taurama and Open College); 12–15 interviews; tree test of the IA; content audit of existing official pages and PDFs. **Technical spike:** Compose MP on iOS with Room KMP FTS; bundle signing | IA labels validated. Top 30 tasks and their owners agreed. Brand approval received. Device lab bought |
| **1. Core UX and content system (MVP)** | ~5 months | KMP shared core. Android, iOS and the static web/PWA. Home, Browse, guides (structured), decision helpers, FAQs, Systems, Contacts, **Get help now**, **Key dates**, offline search with synonyms, Saved (guides and PDFs), new-student checklist, 2-question setup, Settings, freshness rules, feedback ("Report a problem" by email). **Content repository with validation, office sign-off records, preview builds, signed bundle pipeline, archive and rollback** (no staff self-publishing). Privacy-first analytics. Accessibility audit. Beta with about 100 students and staff for 4 weeks | Top 30 tasks published and approved. Performance budgets met on the device lab. WCAG 2.2 AA audit passed. Store approval under UPNG accounts. Every office with content has a named owner who has signed off its items. The content team meets its turnaround targets during the beta |
| **2. Notices and engagement** | ~3 months | Notices with audience targeting. Push (FCM, APNs, Web Push) with two-person approval for urgent notices. System status. "Was this helpful?" votes. Content health dashboard. Office "open now" with exceptions (holidays). Tok Pisin for Get help now and the most-used guides, *if confirmed*. Zero-rating talks with mobile operators | Notices replace ad-hoc channels for at least one office. Push opt-in rate at least 50%. Median time from an office's request to a published notice under 1 working day |
| **3. Sign-in and personal information** | 4–6 months, **depending on UIS and API readiness** | Sign in with the UPNG Google account (OIDC) and Passkeys. A small integration API (backend-for-frontend) in front of the UIS: **my fee balance and holds, my registration status, my timetable, my results** (read-only, cached and encrypted on the device with a "last updated" time). Library account (loans and due dates) if the library system exposes an API. Digital student ID *if* UPNG security policy allows it. Deep links into the official Moodle mobile app instead of rebuilding Moodle | Privacy impact assessment approved. Security review and penetration test passed. Personal data works read-only offline with clear staleness labels |
| **4. Deeper services** | Ongoing | Campus maps (offline vector, small). Events and clubs. Service requests (transcript requests, ID replacement) with status tracking. Native surveys (replacing external forms). Staff-facing view. Wider translation | Decided by Phase 1–3 analytics and student feedback |

**Explicitly out of scope for all phases above unless re-decided:** chatbots, conversational AI and AI-generated answers. The structured, owned and dated content model built here is the right foundation if UPNG ever considers this, but accuracy and governance come first.

### Phase 1 build order (suggested 2-week sprints)

1. Design tokens, theme, top bar, nav shell on Android, iOS and the web. Content schema v1 with seed migration.
2. Shared sync, signing and database. Bundle pipeline end to end (content repository → CDN → app) with a single guide type.
3. Home, Browse, the Guide template, Systems and Contacts. Web pages generated.
4. Search with synonyms (mobile FTS and web Pagefind). Get help now. Key dates.
5. Saved, offline PDFs, the checklist, setup, Settings, Data saver.
6. Freshness, feedback, analytics. Overdue report and preview builds.
7. Accessibility and performance hardening, Baseline Profiles, device-lab fixes.
8. Beta, content sprint (owners write and approve the top 30 tasks), store submission.

Content work runs **in parallel from sprint 1**. In practice, content readiness, not code, decides the launch date.

---

## 7. Assumptions, open questions, risks and confirmations

### 7.1 Assumptions

1. UPNG wants an official app and will name a **product owner** with authority across offices.
2. Phase 1 can launch **without integrating with the UIS or any personal data**. Its value comes from accurate, findable, offline information.
3. Offices can respond to change requests and sign-off emails within the turnaround targets in §4.4, with a deputy when the owner is away.
4. Most students use **Android phones on prepaid mobile data**, with a meaningful minority on iPhone. The Phase 0 survey will confirm this.
5. **English** is the primary language of content. Tok Pisin is valuable for urgent and welfare content but needs confirmation and translation capacity.
6. UPNG can provide or approve a **subdomain** (for example `app.upng.ac.pg`) and CDN hosting.
7. The existing open-source code can be reused. Its licence allows this, and the original author agrees to transfer or coordinate.
8. Hosting costs stay low because Phase 1 is static (a CDN and a build pipeline, with no servers to run).

### 7.2 Open questions for UPNG stakeholders

**Brand and authority**

- Which office approves use of the crest, name and motto? Is there a written brand guideline with exact colour values, a reversed crest, minimum sizes and an official typeface?
- The motto "Premier University of PNG and the Pacific" is confirmed. Does the brand guideline say how to style it (capitalisation, "PNG" or "Papua New Guinea", placement with the crest)?
- Is the crest registered with IPOPNG? Who handles takedowns of fake apps?
- Which app icon option is approved (section 5.1, rule 7)?
- Who owns the Google Play and Apple developer accounts? Do these accounts exist, and is the D-U-N-S number or organisation verification in place?

**Content governance**

- Who is the **central content lead** (Marketing and Public Relations, the Registrar's Office, or Student Services)?
- Which named owner and reviewer will each unit provide (Registrar, Finance, ICT, Library, Student Services, Accommodation, Security, Open College, Taurama)?
- What review windows will UPNG accept (proposed: urgent contacts 30 days, fees and dates per semester, other guides 6 months)?
- Who may publish **urgent notices** out of hours?
- What is the record-retention requirement for published content and approval logs?

**Students and services**

- Which campuses and centres, and which student categories (for example Open College centres and postgraduates), need distinct content?
- What are the current official channels for notices (website, social media pages, email, notice boards)? Should the app replace any of them, or only mirror them?
- Is Tok Pisin content wanted? For which areas?
- Are there official fee schedules, timetables and academic calendars in a structured form, or only PDFs?

**Technology and integration**

- Which system is the UIS (ERP) built on? Does it have, or could it gain, APIs for fee status, registration, timetables and results? Who owns it?
- Who hosts the content bundle and website (UPNG ICT or a managed CDN)? Are there data-residency requirements?
- When should staff self-publishing (§4.5) be reconsidered, and would UPNG ICT host a CMS then?
- Who will maintain the app after launch: UPNG ICT, a vendor on contract, or both? What handover is expected?
- Is the code to be open source? (Recommended: yes for the code, with the brand assets restricted.)
- Would UPNG approach mobile operators about **zero-rating** the app's domain and CDN?

**Legal and privacy**

- Which privacy policy and data-protection obligations apply (UPNG's online privacy policy, and PNG's developing national data-governance framework)? Who signs off a privacy impact assessment for Phase 3?
- What disclaimer wording is required where the app summarises official documents?

### 7.3 Risks and mitigations

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| **No written brand authority**, or slow approval | Medium | High (store rejection, reputation) | Make it a Phase 0 gate. Design so the crest can be swapped in late (it is isolated in the `brand-assets` module). Prepare a wordmark-only fallback |
| **Content goes stale** (owners leave, nobody reviews) | High | High (wrong deadlines or fees cause real harm) | Named owners with deputies. Expiry rules shown to students. A weekly overdue report to offices. A monthly content health summary to the product owner. The content lead can unpublish overdue critical items |
| **The central content team becomes a bottleneck** (staff don't publish themselves in this phase) | Medium | Medium | Turnaround targets, a simple request form, a deputy content editor, and the deferred CMS (§4.5) ready to add without app changes |
| **Connectivity and data costs** stop installs or updates | High | Medium | A ≤ 10 MB install, full offline seed, tiny deltas, Wi-Fi-only option, a web version with no install needed, an APK for sharing between phones, and zero-rating talks |
| **Low-end device performance** | Medium | Medium | Performance budgets enforced in CI. A physical device lab. Baseline Profiles. No heavy images or animation |
| **Compose Multiplatform on iOS** has gaps (accessibility, Dynamic Type, platform feel) | Medium | Medium | A Phase 0 spike. Native SwiftUI screens for any area that fails QA (Compose MP interoperates with SwiftUI). The shared KMP logic is unaffected either way |
| **Fake or phishing apps** use UPNG branding | Medium | High | UPNG-owned store accounts. Signed content. Official download links published on `upng.ac.pg`. IPOPNG registration. A monitoring and takedown process. No credential entry inside the app |
| **Content repository or pipeline compromise** publishes false official content | Low | High | Two-factor authentication, protected branches with required review, signed bundles, an audit trail in version history, and rollback to an archived bundle |
| **UIS integration is delayed** or has no API (Phase 3) | High | Medium | Phase 1 and 2 don't depend on it. A backend-for-frontend layer isolates the apps from the UIS. Start the conversation with UIS owners in Phase 0 |
| **Confusion with the unofficial app** | Medium | Medium | Agree a transition with its author: either it gets an update that points to the official app, or it is unpublished. The code can be contributed upstream |
| **Unplanned disruptions** (closures, strikes, system outages) are exactly when students need answers | Medium | High | Get help now and urgent notices are designed for this. An emergency publisher role. System status messages. The web version is reachable without an install |
| **Vendor lock-in or loss of maintainers** | Medium | High | Open standards (JSON Schema, a static bundle). Plain Markdown and JSON content. Documented pipelines. UPNG owns all accounts and repositories. Handover is part of each phase's exit criteria |

### 7.4 What needs UPNG sign-off before build (Phase 0 gates)

- [ ] Written authorisation to use the crest, name and motto, and master artwork received
- [ ] Product owner and central content lead named
- [ ] Owner and reviewer named for each of the top 30 tasks
- [ ] Store accounts (Google Play, Apple) under UPNG, and a `upng.ac.pg` subdomain allocated
- [ ] Content hosting decision (UPNG ICT or managed CDN) and a change-request channel for offices
- [ ] Review windows and urgent-publishing policy approved
- [ ] Privacy policy for the app approved (Phase 1 collects no personal data, only aggregate analytics)
- [ ] Transition plan agreed with the author of the unofficial app
- [ ] IA labels validated by the student tree test

---

## 8. Check against the success criteria

| Criterion | Where it is addressed |
|---|---|
| Self-contained and actionable for tech and design teams | Decisions in §0; architecture, repository layout and budgets in §3; content types and workflow in §4; tokens and component specs in §5; sprint order in §6 |
| Concrete, student-centred UX for low-data and variable connectivity | Task-based IA (§2.2), six concrete flows (§2.4), screen templates (§2.5), the connectivity behaviour table (§2.6), performance budgets (§3.4) |
| Branding that respects official identity and is practical | Crest rules, caveats and licensing (§5.1); a contrast-checked palette and tokens (§5.2); formal-but-light typography (§5.3) |
| A content system staff can realistically run | Offices only send and sign off changes; a small content team edits, reviews and publishes with validation, preview and rollback. Staff self-publishing is deferred but designed for (§4) |
| A coherent, maintainable multi-platform strategy | KMP shared core, Compose MP for mobile, a static web from the same signed bundle, schema-generated types, no custom backend in Phase 1 (§3) |
| Explicit assumptions and open questions | §7.1–7.4 |
| Goes beyond the existing app where students clearly benefit | Get help now, key dates and "Right now" cards, decision helpers, the new-student checklist, freshness expiry, signed content, shareable web URLs, a feedback loop and a content health dashboard |
| Chatbot excluded | §0 scope and §6 |
