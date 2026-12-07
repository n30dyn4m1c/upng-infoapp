#!/usr/bin/env python3
"""Builds the bundled seed content (app/src/main/assets/seed/) from seed-content/.

The output uses the same format as the hosted content bundle (schema version 1):
manifest.json plus one JSON array per collection. Run it after editing seed-content/:

    python3 scripts/build_seed.py

Guides are Markdown files with a small YAML-style front matter block (key: value,
lists as [a, b]). Other collections are plain JSON arrays.
"""
import gzip
import hashlib
import json
import pathlib
import sys
from datetime import date, datetime, timedelta, timezone

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "seed-content"
OUT = ROOT / "app" / "src" / "main" / "assets" / "seed"
SCHEMA_VERSION = 1
COLLECTIONS = ("topics", "guides", "faqs", "links", "surveys", "contacts", "dates", "checklist")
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
                   for name in COLLECTIONS if name != "guides"}
    collections["guides"] = [parse_front_matter(p) for p in sorted((SRC / "guides").glob("*.md"))]
    return collections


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
                      ("contacts", "id"), ("dates", "id"), ("checklist", "id")):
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
    if errors:
        sys.exit("Seed content is invalid:\n  " + "\n  ".join(errors))


def report_reviews(c: dict) -> None:
    """Prints guides that are past or near their review date (the weekly overdue report)."""
    today = date.today()
    for g in sorted(c["guides"], key=lambda g: g.get("reviewDue", "9999")):
        due = g.get("reviewDue")
        if due and date.fromisoformat(due) <= today + timedelta(days=30):
            state = "OVERDUE" if date.fromisoformat(due) < today else "due soon"
            print(f"  review {state}: {g['slug']} (owner: {g.get('owner') or '?'}, due {due})")


def main() -> None:
    c = load()
    validate(c)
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
