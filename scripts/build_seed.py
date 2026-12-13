#!/usr/bin/env python3
"""Builds the bundled seed content (app/src/main/assets/seed/) from seed-content/.

The output uses the same format as the hosted content bundle (schema version 1):
manifest.json plus one JSON array per collection. Run it after editing seed-content/:

    python3 scripts/build_seed.py
    python3 scripts/build_seed.py --audit-report            # Markdown checklist to stdout
    python3 scripts/build_seed.py --audit-report audit.md   # ... or to a file

--audit-report validates the content and prints a sign-off checklist for the ICT Division
(guides due for review, missing optional metadata, unconfirmed details). It does not write
the bundled assets.

Guides are Markdown files with a small YAML-style front matter block (key: value,
lists as [a, b]). Other collections are plain JSON arrays.
"""
import argparse
import gzip
import hashlib
import json
import pathlib
import re
import sys
from datetime import date, datetime, timedelta, timezone

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "seed-content"
OUT = ROOT / "app" / "src" / "main" / "assets" / "seed"
SCHEMA_VERSION = 1
COLLECTIONS = ("topics", "guides", "faqs", "links", "surveys", "contacts", "dates", "checklist",
               "status", "troubleshooters", "synonyms")
STATUS_VALUES = {"operational", "degraded", "outage", "maintenance", "unknown"}
# Words that mark a detail as not yet confirmed by the owning office. The audit lists every one.
UNCONFIRMED = re.compile(r"\bunconfirmed\b|being confirmed|being added|to be confirmed|not yet confirmed", re.I)
CAMPUSES = {"waigani", "taurama", "open-college"}
STUDENT_TYPES = {"new", "continuing", "postgraduate"}
# Section 3.3 of the proposal: the whole compressed bundle must stay small for students on mobile data.
SIZE_BUDGET_BYTES = 300 * 1024
IN_SHORT_MAX = 300


def parse_front_matter(path: pathlib.Path) -> dict:
    text = path.read_text(encoding="utf-8")
    if not text.startswith("---\n"):
        sys.exit(f"{path}: missing front matter")
    _, header, body = text.split("---\n", 2)
    item: dict = {}
    for line in header.strip().splitlines():
        key, _, value = line.partition(":")
        key, value = key.strip(), value.strip()
        if value.startswith("[") and value.endswith("]"):
            item[key] = [v.strip() for v in value[1:-1].split(",") if v.strip()]
        elif value in ("true", "false"):
            item[key] = value == "true"
        else:
            item[key] = value
    item["body"] = body.strip() + "\n"
    return item


def load() -> dict:
    collections = {name: json.loads((SRC / f"{name}.json").read_text(encoding="utf-8"))
                   for name in COLLECTIONS if name not in ("guides", "troubleshooters")}
    collections["guides"] = [parse_front_matter(p) for p in sorted((SRC / "guides").glob("*.md"))]
    trees = [json.loads(p.read_text(encoding="utf-8")) for p in sorted((SRC / "troubleshooters").glob("*.json"))]
    collections["troubleshooters"] = sorted(trees, key=lambda t: (t.get("order", 0), t.get("id", "")))
    return collections


def is_instant_or_date(value) -> bool:
    if is_date(value):
        return True
    try:
        datetime.fromisoformat(str(value).replace("Z", "+00:00"))
        return "T" in str(value)
    except ValueError:
        return False


def is_date(value) -> bool:
    try:
        date.fromisoformat(value)
        return True
    except (TypeError, ValueError):
        return False


def validate(c: dict) -> None:
    errors = []
    topics = {t["slug"] for t in c["topics"]}
    guides = {g["slug"] for g in c["guides"]}
    links = {link["id"] for link in c["links"]}
    contacts = {x["id"] for x in c["contacts"]}
    for name, key in (("topics", "slug"), ("guides", "slug"), ("faqs", "id"), ("links", "id"), ("surveys", "id"),
                      ("contacts", "id"), ("dates", "id"), ("checklist", "id"), ("status", "id"),
                      ("troubleshooters", "id"), ("synonyms", "id")):
        ids = [i[key] for i in c[name]]
        dupes = {i for i in ids if ids.count(i) > 1}
        if dupes:
            errors.append(f"{name}: duplicate {key}s {sorted(dupes)}")
    for g in c["guides"]:
        slug = g.get("slug")
        for field in ("slug", "topic", "title", "reviewedAt", "inShort"):
            if not g.get(field):
                errors.append(f"guide {slug}: missing {field}")
        if g.get("topic") not in topics:
            errors.append(f"guide {slug}: unknown topic {g.get('topic')}")
        if len(g.get("inShort", "")) > IN_SHORT_MAX:
            errors.append(f"guide {slug}: inShort is longer than {IN_SHORT_MAX} characters")
        for field in ("reviewedAt", "reviewDue"):
            if field in g and not is_date(g[field]):
                errors.append(f"guide {slug}: {field} must be YYYY-MM-DD")
        for r in g.get("related", []):
            if r not in guides:
                errors.append(f"guide {slug}: unknown related guide {r}")
        for r in g.get("links", []):
            if r not in links:
                errors.append(f"guide {slug}: unknown link {r}")
        for r in g.get("contacts", []):
            if r not in contacts:
                errors.append(f"guide {slug}: unknown contact {r}")
        for r in g.get("campuses", []):
            if r not in CAMPUSES:
                errors.append(f"guide {slug}: unknown campus {r}")
        for r in g.get("students", []):
            if r not in STUDENT_TYPES:
                errors.append(f"guide {slug}: unknown student type {r}")
    for f in c["faqs"]:
        if f["topic"] not in topics:
            errors.append(f"faq {f['id']}: unknown topic {f['topic']}")
    for link in c["links"]:
        if link.get("topic") and link["topic"] not in topics:
            errors.append(f"link {link['id']}: unknown topic {link['topic']}")
        if link.get("loginGuide") and link["loginGuide"] not in guides:
            errors.append(f"link {link['id']}: unknown loginGuide {link['loginGuide']}")
        if not link["url"].startswith("https://"):
            errors.append(f"link {link['id']}: url must be https")
        for r in link.get("campuses", []):
            if r not in CAMPUSES:
                errors.append(f"link {link['id']}: unknown campus {r}")
    for x in c["contacts"]:
        if not x.get("name"):
            errors.append(f"contact {x['id']}: missing name")
        if x.get("topic") and x["topic"] not in topics:
            errors.append(f"contact {x['id']}: unknown topic {x['topic']}")
        if x.get("guide") and x["guide"] not in guides:
            errors.append(f"contact {x['id']}: unknown guide {x['guide']}")
        for phone in x.get("phones", []):
            if not phone.replace(" ", "").replace("+", "").isdigit():
                errors.append(f"contact {x['id']}: phone {phone!r} must be digits")
        if x.get("source") and not x["source"].startswith("https://"):
            errors.append(f"contact {x['id']}: source must be https")
    for d in c["dates"]:
        if not is_date(d.get("start")) or ("end" in d and not is_date(d["end"])):
            errors.append(f"date {d['id']}: start and end must be YYYY-MM-DD")
        if d.get("guide") and d["guide"] not in guides:
            errors.append(f"date {d['id']}: unknown guide {d['guide']}")
    for item in c["checklist"]:
        if item.get("guide") and item["guide"] not in guides:
            errors.append(f"checklist {item['id']}: unknown guide {item['guide']}")
    validate_status(c, guides, errors)
    validate_troubleshooters(c, guides, topics, errors)
    validate_synonyms(c, errors)
    if errors:
        sys.exit("Seed content is invalid:\n  " + "\n  ".join(errors))


def validate_status(c: dict, guides: set, errors: list) -> None:
    for x in c["status"]:
        sid = x.get("id")
        for field in ("id", "name", "status", "summary", "updatedAt"):
            if not x.get(field):
                errors.append(f"status {sid}: missing {field}")
        if x.get("status") not in STATUS_VALUES:
            errors.append(f"status {sid}: status must be one of {sorted(STATUS_VALUES)}")
        if x.get("updatedAt") and not is_instant_or_date(x["updatedAt"]):
            errors.append(f"status {sid}: updatedAt must be YYYY-MM-DD or an ISO-8601 time")
        for r in x.get("campusScope", []):
            if r not in CAMPUSES:
                errors.append(f"status {sid}: unknown campus {r}")
        if x.get("relatedGuideSlug") and x["relatedGuideSlug"] not in guides:
            errors.append(f"status {sid}: unknown relatedGuideSlug {x['relatedGuideSlug']}")
        if x.get("source") and not x["source"].startswith("https://"):
            errors.append(f"status {sid}: source must be https")


def validate_troubleshooters(c: dict, guides: set, topics: set, errors: list) -> None:
    services = {x["id"] for x in c["status"]}
    categories = topics | {"other"}
    for t in c["troubleshooters"]:
        tid = t.get("id")
        for field in ("id", "title", "startNodeId", "nodes"):
            if not t.get(field):
                errors.append(f"troubleshooter {tid}: missing {field}")
        if t.get("serviceId") and t["serviceId"] not in services:
            errors.append(f"troubleshooter {tid}: unknown serviceId {t['serviceId']}")
        if t.get("topic") and t["topic"] not in topics:
            errors.append(f"troubleshooter {tid}: unknown topic {t['topic']}")
        nodes = {}
        for n in t.get("nodes", []):
            if n.get("id") in nodes:
                errors.append(f"troubleshooter {tid}: duplicate node {n.get('id')}")
            nodes[n.get("id")] = n
        if t.get("startNodeId") not in nodes:
            errors.append(f"troubleshooter {tid}: unknown startNodeId {t.get('startNodeId')}")
            continue
        for n in nodes.values():
            where = f"troubleshooter {tid} node {n.get('id')}"
            if not n.get("question"):
                errors.append(f"{where}: missing question")
            if not n.get("options"):
                errors.append(f"{where}: needs at least one option")
            for o in n.get("options", []):
                targets = [k for k in ("next", "guideSlug", "escalate") if o.get(k)]
                if not o.get("label"):
                    errors.append(f"{where}: option missing label")
                if len(targets) != 1:
                    errors.append(f"{where}: option {o.get('label')!r} needs exactly one of next, guideSlug, escalate")
                if o.get("next") and o["next"] not in nodes:
                    errors.append(f"{where}: unknown next node {o['next']}")
                if o.get("guideSlug") and o["guideSlug"] not in guides:
                    errors.append(f"{where}: unknown guideSlug {o['guideSlug']}")
                if o.get("escalate") and o["escalate"].get("issueCategory") not in categories:
                    errors.append(f"{where}: escalate.issueCategory must be a topic slug or 'other'")
        # Every node reachable from the start, and no loops (the wizard's progress needs a tree or DAG).
        seen, stack = set(), []

        def visit(node_id):
            if node_id in stack:
                errors.append(f"troubleshooter {tid}: loop through node {node_id}")
                return
            if node_id in seen or node_id not in nodes:
                return
            stack.append(node_id)
            for o in nodes[node_id].get("options", []):
                if o.get("next"):
                    visit(o["next"])
            stack.pop()
            seen.add(node_id)
        visit(t["startNodeId"])
        for unreachable in sorted(set(nodes) - seen):
            errors.append(f"troubleshooter {tid}: node {unreachable} can't be reached from the start")


def validate_synonyms(c: dict, errors: list) -> None:
    owner = {}
    for g in c["synonyms"]:
        terms = g.get("terms", [])
        if len(terms) < 2:
            errors.append(f"synonyms {g.get('id')}: needs at least two terms")
        for term in terms:
            if term != term.lower().strip() or not term:
                errors.append(f"synonyms {g.get('id')}: term {term!r} must be lowercase and trimmed")
            if term in owner and owner[term] != g.get("id"):
                errors.append(f"synonyms: term {term!r} is in both {owner[term]} and {g.get('id')}")
            owner[term] = g.get("id")


def audit_report(c: dict, today: date | None = None) -> str:
    """A Markdown checklist the ICT Division can review and sign off in one sitting."""
    today = today or date.today()
    soon = today + timedelta(days=60)
    lines = [
        "# UPNG ICT Services: content audit",
        "",
        f"Generated {today.isoformat()} by `python3 scripts/build_seed.py --audit-report`.",
        "Tick each item once the ICT Division has confirmed it, or note the correction next to it.",
        "",
    ]

    def section(title: str, items: list, empty: str) -> None:
        lines.append(f"## {title}")
        lines.append("")
        lines.extend(items or [f"_{empty}_"])
        lines.append("")

    reviews = []
    for g in sorted(c["guides"], key=lambda g: g.get("reviewDue", "9999")):
        due = g.get("reviewDue")
        if due and date.fromisoformat(due) <= soon:
            state = "**overdue**" if date.fromisoformat(due) < today else "due soon"
            reviews.append(f"- [ ] Guide `{g['slug']}` ({g['title']}): review {state}, due {due}. Owner: {g.get('owner') or '?'}")
    section("Guides due for review (next 60 days)", reviews, "No guide is due for review in the next 60 days.")

    missing = []
    for g in c["guides"]:
        gaps = [f for f in ("summary", "owner", "reviewDue", "keywords") if not g.get(f)]
        if not g.get("contacts"):
            gaps.append("contacts")
        if gaps:
            missing.append(f"- [ ] Guide `{g['slug']}`: missing {', '.join(gaps)}")
    for x in c["contacts"]:
        gaps = [f for f in ("source", "reviewedAt") if not x.get(f)]
        if not x.get("phones") and not x.get("emails"):
            gaps.append("phone or email")
        if gaps:
            missing.append(f"- [ ] Contact `{x['id']}` ({x['name']}): missing {', '.join(gaps)}")
    for link in c["links"]:
        if link.get("fileType") and not link.get("sizeBytes"):
            missing.append(f"- [ ] Link `{link['id']}`: document without sizeBytes")
    for x in c["status"]:
        if not x.get("relatedGuideSlug"):
            missing.append(f"- [ ] Service status `{x['id']}`: missing relatedGuideSlug")
    section("Missing optional metadata", missing, "Nothing missing.")

    unconfirmed = []
    for x in c["contacts"]:
        if UNCONFIRMED.search(x.get("note", "")):
            unconfirmed.append(f"- [ ] Contact `{x['id']}` ({x['name']}): {x['note']}")
    for g in c["guides"]:
        for line in g["body"].splitlines():
            if UNCONFIRMED.search(line):
                unconfirmed.append(f"- [ ] Guide `{g['slug']}`: {line.lstrip('> ').strip()}")
    for t in c["troubleshooters"]:
        for n in t["nodes"]:
            for text in (n.get("question", ""), n.get("detail", "")):
                if UNCONFIRMED.search(text):
                    unconfirmed.append(f"- [ ] Troubleshooter `{t['id']}` step `{n['id']}`: {text}")
    for x in c["status"]:
        if x["status"] == "unknown":
            unconfirmed.append(f"- [ ] Service status `{x['id']}` ({x['name']}): status is `unknown`. "
                               "Confirm how the ICT Division will publish outages for this system.")
    section("Unconfirmed details and placeholders", unconfirmed, "No unconfirmed details.")

    trees = [f"- [ ] Troubleshooter `{t['id']}` ({t['title']}): {len(t['nodes'])} steps. "
             "Check every question and answer against current ICT procedure." for t in c["troubleshooters"]]
    section("Troubleshooters to walk through", trees, "No troubleshooters.")

    lines += [
        "## Sign-off",
        "",
        "- Reviewed by (name, role, ICT Division): ______________________",
        "- Date: ______________________",
        "- Corrections sent to the content team: yes / no",
        "",
    ]
    return "\n".join(lines)


def report_reviews(c: dict) -> None:
    """Prints guides that are past or near their review date (the weekly overdue report)."""
    today = date.today()
    for g in sorted(c["guides"], key=lambda g: g.get("reviewDue", "9999")):
        due = g.get("reviewDue")
        if due and date.fromisoformat(due) <= today + timedelta(days=30):
            state = "OVERDUE" if date.fromisoformat(due) < today else "due soon"
            print(f"  review {state}: {g['slug']} (owner: {g.get('owner') or '?'}, due {due})")


def main() -> None:
    parser = argparse.ArgumentParser(description="Check seed-content/ and build the bundled seed.")
    parser.add_argument("--audit-report", nargs="?", const="-", metavar="PATH",
                        help="print a Markdown sign-off checklist (to PATH, or stdout) instead of building")
    args = parser.parse_args()
    c = load()
    validate(c)
    if args.audit_report:
        report = audit_report(c)
        if args.audit_report == "-":
            print(report)
        else:
            pathlib.Path(args.audit_report).write_text(report + "\n", encoding="utf-8")
            print(f"Wrote {args.audit_report}")
        return
    report_reviews(c)
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()
    refs = {}
    compressed = 0
    for name in COLLECTIONS:
        data = json.dumps(c[name], ensure_ascii=False, indent=1, sort_keys=True).encode("utf-8")
        digest = hashlib.sha256(data).hexdigest()[:12]
        file = f"{name}.{digest}.json"
        (OUT / file).write_bytes(data)
        refs[name] = {"file": file, "hash": digest, "count": len(c[name])}
        compressed += len(gzip.compress(data, mtime=0))
    if compressed > SIZE_BUDGET_BYTES:
        sys.exit(f"Bundle is {compressed // 1024} KB compressed, over the {SIZE_BUDGET_BYTES // 1024} KB budget")
    manifest = {
        "schemaVersion": SCHEMA_VERSION,
        "builtAt": datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "minAppVersion": 1,
        "collections": refs,
    }
    (OUT / "manifest.json").write_text(json.dumps(manifest, indent=1) + "\n", encoding="utf-8")
    print(f"Wrote {OUT.relative_to(ROOT)}: " + ", ".join(f"{k}={v['count']}" for k, v in refs.items())
          + f" ({compressed / 1024:.1f} KB compressed)")


if __name__ == "__main__":
    main()
