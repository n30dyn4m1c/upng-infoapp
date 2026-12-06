#!/usr/bin/env python3
"""Builds the bundled seed content (app/src/main/assets/seed/) from seed-content/.

The output uses the same format as the hosted content bundle (schema version 1):
manifest.json plus one JSON array per collection. Run it after editing seed-content/:

    python3 scripts/build_seed.py

Guides are Markdown files with a small YAML-style front matter block (key: value,
lists as [a, b]). Other collections are plain JSON arrays.
"""
import hashlib
import json
import pathlib
import sys
from datetime import datetime, timezone

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "seed-content"
OUT = ROOT / "app" / "src" / "main" / "assets" / "seed"
SCHEMA_VERSION = 1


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
                   for name in ("topics", "faqs", "links", "surveys")}
    collections["guides"] = [parse_front_matter(p) for p in sorted((SRC / "guides").glob("*.md"))]
    return collections


def validate(c: dict) -> None:
    errors = []
    topics = {t["slug"] for t in c["topics"]}
    guides = {g["slug"] for g in c["guides"]}
    for name, key in (("topics", "slug"), ("guides", "slug"), ("faqs", "id"), ("links", "id"), ("surveys", "id")):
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
    if errors:
        sys.exit("Seed content is invalid:\n  " + "\n  ".join(errors))


def main() -> None:
    c = load()
    validate(c)
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()
    refs = {}
    for name in ("topics", "guides", "faqs", "links", "surveys"):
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
