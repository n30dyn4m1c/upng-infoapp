#!/usr/bin/env python3
"""Sends an FCM push for each newly published notice marked "push": true.

Runs in the content repository's publish workflow after the bundle is deployed (see
docs/notices-and-push.md). Duplicate protection: the ids already pushed are kept in a
JSON list (the "sent" file, which the workflow stores next to the deployed manifest).
A notice is pushed only if its id is not in that list, so re-running the workflow never
sends twice. The updated list is written even if a send fails part way.

    python3 scripts/push_notices.py --notices notices.json --sent sent.json --sent-out sent.json \\
        --project-id my-firebase-project [--dry-run]

Credentials: a service account with the "Firebase Cloud Messaging API Admin" role, as a JSON
key file in GOOGLE_APPLICATION_CREDENTIALS (needs `pip install google-auth requests`).
Nothing is needed for --dry-run.
"""
import argparse
import json
import os
import pathlib
import re
import sys
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone

PUSH_TOPICS = {"all", "campus-waigani", "campus-taurama", "first-year", "postgraduate"}
FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging"
BODY_LIMIT = 160


def parse_instant(value):
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    except (AttributeError, ValueError):
        return None
    return parsed if parsed.tzinfo else None


def push_text(notice: dict) -> str:
    """Short notification text: pushText if set, else the start of the body without Markdown."""
    text = notice.get("pushText") or notice.get("body", "")
    text = re.sub(r"\[([^\]]+)]\([^)]*\)", r"\1", text)
    text = re.sub(r"[*_`#>|]+", " ", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text if len(text) <= BODY_LIMIT else text[: BODY_LIMIT - 1].rstrip() + "…"


def due_notices(notices: list, sent: set, now: datetime, max_age: timedelta) -> list:
    """Notices to push now: push is true, not sent before, published (not in the future),
    not older than max_age (so turning on the pipeline doesn't push old notices), not expired."""
    due = []
    for n in notices:
        if not n.get("push") or n["id"] in sent:
            continue
        published = parse_instant(n.get("publishedAt", ""))
        if published is None or published > now or now - published > max_age:
            continue
        expires = parse_instant(n.get("expiresAt") or "")
        if expires is not None and expires <= now:
            continue
        due.append(n)
    return due


def fcm_message(notice: dict) -> dict:
    topic = notice.get("pushTopic", "all")
    if topic not in PUSH_TOPICS:
        raise ValueError(f"notice {notice['id']}: unknown pushTopic {topic}")
    urgent = bool(notice.get("urgent"))
    # A data message, so the app picks the channel (Urgent makes a sound, General is quiet).
    return {
        "message": {
            "topic": topic,
            "data": {
                "noticeId": notice["id"],
                "title": notice["title"],
                "body": push_text(notice),
                "urgent": "true" if urgent else "false",
            },
            "android": {
                "priority": "high" if urgent else "normal",
                "ttl": "86400s",
                "collapse_key": notice["id"],
            },
        }
    }


def access_token() -> str:
    try:
        import google.auth.transport.requests
        from google.oauth2 import service_account
    except ImportError:
        sys.exit("google-auth is not installed: pip install google-auth requests")
    path = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
    if not path:
        sys.exit("Set GOOGLE_APPLICATION_CREDENTIALS to a service account key file")
    creds = service_account.Credentials.from_service_account_file(path, scopes=[FCM_SCOPE])
    creds.refresh(google.auth.transport.requests.Request())
    return creds.token


def send(project_id: str, token: str, message: dict) -> None:
    request = urllib.request.Request(
        f"https://fcm.googleapis.com/v1/projects/{project_id}/messages:send",
        data=json.dumps(message).encode("utf-8"),
        headers={"Authorization": f"Bearer {token}", "Content-Type": "application/json; charset=utf-8"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        response.read()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--notices", required=True, type=pathlib.Path, help="notices JSON array (source or built bundle)")
    parser.add_argument("--sent", type=pathlib.Path, help="JSON list of notice ids already pushed (missing = none)")
    parser.add_argument("--sent-out", type=pathlib.Path, help="where to write the updated list")
    parser.add_argument("--project-id", help="Firebase project id (required unless --dry-run)")
    parser.add_argument("--max-age-hours", type=float, default=72, help="skip notices published longer ago (default 72)")
    parser.add_argument("--dry-run", action="store_true", help="print the messages instead of sending them")
    args = parser.parse_args()

    notices = json.loads(args.notices.read_text(encoding="utf-8"))
    sent = set(json.loads(args.sent.read_text(encoding="utf-8"))) if args.sent and args.sent.exists() else set()
    due = due_notices(notices, sent, datetime.now(timezone.utc), timedelta(hours=args.max_age_hours))
    print(f"{len(due)} notice(s) to push; {len(sent)} pushed before")
    if not due:
        if args.sent_out:
            args.sent_out.write_text(json.dumps(sorted(sent), indent=1) + "\n", encoding="utf-8")
        return 0

    if not args.dry_run and not args.project_id:
        sys.exit("--project-id is required unless --dry-run")
    token = None if args.dry_run else access_token()
    failed = 0
    try:
        for notice in due:
            message = fcm_message(notice)
            if args.dry_run:
                print(json.dumps(message, ensure_ascii=False, indent=1))
                continue
            try:
                send(args.project_id, token, message)
            except urllib.error.HTTPError as e:
                failed += 1
                print(f"FAILED {notice['id']}: HTTP {e.code} {e.read().decode('utf-8', 'replace')}", file=sys.stderr)
                continue
            sent.add(notice["id"])
            print(f"pushed {notice['id']} to topic {message['message']['topic']}")
    finally:
        # Record what was sent even if something went wrong, so a re-run can't repeat it.
        if args.sent_out and not args.dry_run:
            args.sent_out.write_text(json.dumps(sorted(sent), indent=1) + "\n", encoding="utf-8")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
