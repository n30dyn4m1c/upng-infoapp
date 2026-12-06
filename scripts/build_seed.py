#!/usr/bin/env python3
"""Builds the bundled seed content (app/src/main/assets/seed/) from seed-content/.

The output uses the same format as the hosted content bundle (schema version 1):
manifest.json plus one JSON array per collection. Run it after editing seed-content/:

    python3 scripts/build_seed.py

Guides are Markdown files with a small YAML-style front matter block (key: value,
lists as [a, b]). Other collections are plain JSON arrays.

Notices are validated here and by the publish pipeline (scripts/push_notices.py reads the
same fields). The bundle keeps only notices published in the last NOTICE_MAX_AGE_DAYS days.
"""
import hashlib
import json
import pathlib
import sys
from datetime import datetime, timedelta, timezone

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "seed-content"
OUT = ROOT / "app" / "src" / "main" / "assets" / "seed"
SCHEMA_VERSION = 1
COLLECTIONS = ("topics", "guides", "faqs", "links", "surveys", "notices")
NOTICE_CATEGORIES = {"general", "academic", "registration", "fees", "exams", "events", "campus", "app"}
PUSH_TOPICS = {"all", "campus-waigani", "campus-taurama", "first-year", "postgraduate"}
NOTICE_MAX_AGE_DAYS = 180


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
                   for name in ("topics", "faqs", "links", "surveys", "notices")}
    collections["guides"] = [parse_front_matter(p) for p in sorted((SRC / "guides").glob("*.md"))]
    return collections


def validate(c: dict) -> None:
    errors = []
    topics = {t["slug"] for t in c["topics"]}
    guides = {g["slug"] for g in c["guides"]}
    for name, key in (("topics", "slug"), ("guides", "slug"), ("faqs", "id"), ("links", "id"), ("surveys", "id"),
                      ("notices", "id")):
        ids = [i[key] for i in c[name]]
        dupes = {i for i in ids if ids.count(i) > 1}
        if dupes:
            errors.append(f"{name}: duplicate {key}s {sorted(dupes)}")
    for g in c["guides"]:
        for field in ("slug", "topic", "title", "reviewedAt"):
            if not g.get(field):
                errors.append(f"guide {g.get('slug')}: missing {field}")
        if g.get("topic") not in topics:
            errors.append(f"guide {g['slug']}: unknown topic {g.get('topic')}")
        for r in g.get("related", []):
            if r not in guides:
                errors.append(f"guide {g['slug']}: unknown related guide {r}")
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
    errors += validate_notices(c["notices"], guides)
    if errors:
        sys.exit("Seed content is invalid:\n  " + "\n  ".join(errors))


def parse_instant(value: str):
    try:
        return datetime.fromisoformat(value.replace("Z", "+00:00"))
    except (AttributeError, ValueError):
        return None


def validate_notices(notices: list, guides: set) -> list:
    """Checks notice fields. Shared with scripts/push_notices.py."""
    errors = []
    for n in notices:
        nid = n.get("id", "?")
        for field in ("id", "title", "body", "publishedAt"):
            if not n.get(field):
                errors.append(f"notice {nid}: missing {field}")
        published = parse_instant(n.get("publishedAt", ""))
        if n.get("publishedAt") and (published is None or published.tzinfo is None):
            errors.append(f"notice {nid}: publishedAt must be an ISO-8601 instant such as 2027-01-15T00:00:00Z")
        if n.get("expiresAt"):
            expires = parse_instant(n["expiresAt"])
            if expires is None or expires.tzinfo is None:
                errors.append(f"notice {nid}: expiresAt must be an ISO-8601 instant")
            elif published and expires <= published:
                errors.append(f"notice {nid}: expiresAt is before publishedAt")
        if n.get("category", "general") not in NOTICE_CATEGORIES:
            errors.append(f"notice {nid}: unknown category {n.get('category')} (use one of {sorted(NOTICE_CATEGORIES)})")
        if n.get("pushTopic", "all") not in PUSH_TOPICS:
            errors.append(f"notice {nid}: unknown pushTopic {n.get('pushTopic')} (use one of {sorted(PUSH_TOPICS)})")
        if n.get("sourceUrl") and not n["sourceUrl"].startswith("https://"):
            errors.append(f"notice {nid}: sourceUrl must be https")
        for link in n.get("links", []):
            url = link.get("url", "")
            if not link.get("title") or not (url.startswith("https://") or url.startswith("upnghub://")):
                errors.append(f"notice {nid}: each link needs a title and an https:// or upnghub:// url")
            if url.startswith("upnghub://guide/") and url.removeprefix("upnghub://guide/") not in guides:
                errors.append(f"notice {nid}: link to unknown guide {url}")
    return errors


def recent_notices(notices: list, now: datetime) -> list:
    cutoff = now - timedelta(days=NOTICE_MAX_AGE_DAYS)
    return [n for n in notices if parse_instant(n["publishedAt"]) >= cutoff]


def main() -> None:
    c = load()
    validate(c)
    # Like the hosted bundle, carry only recent notices (the plan's 180-day window).
    c["notices"] = recent_notices(c["notices"], datetime.now(timezone.utc))
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()
    refs = {}
    for name in COLLECTIONS:
        data = json.dumps(c[name], ensure_ascii=False, indent=1, sort_keys=True).encode("utf-8")
        digest = hashlib.sha256(data).hexdigest()[:12]
        file = f"{name}.{digest}.json"
        (OUT / file).write_bytes(data)
        refs[name] = {"file": file, "hash": digest, "count": len(c[name])}
    manifest = {
        "schemaVersion": SCHEMA_VERSION,
        "builtAt": datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "minAppVersion": 1,
        "collections": refs,
    }
    (OUT / "manifest.json").write_text(json.dumps(manifest, indent=1) + "\n", encoding="utf-8")
    print(f"Wrote {OUT.relative_to(ROOT)}: " + ", ".join(f"{k}={v['count']}" for k, v in refs.items()))


if __name__ == "__main__":
    main()
