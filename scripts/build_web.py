#!/usr/bin/env python3
"""Builds the UPNG ICT Services web app (a static site and PWA) from seed-content/.

It uses the same content as the Android app, so the two never drift apart:

    python3 scripts/build_web.py            # writes web/dist/
    python3 -m http.server -d web/dist 8000

Every guide and task group gets a real, shareable URL. Pages work without JavaScript;
web/static/app.js adds search, saved guides, the checklist, campus filtering and the
review-date warning. web/static/sw.js (generated precache list) makes the site work offline.
All links are relative, so the site can be served from any folder (for example GitHub Pages).
"""
import hashlib
import html
import json
import pathlib
import re
import shutil
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import build_seed  # noqa: E402  (reuses the seed loader and validator)

ROOT = build_seed.ROOT
STATIC = ROOT / "web" / "static"
OUT = ROOT / "web" / "dist"
APP_NAME = "UPNG ICT Services"
MOTTO = "Premier University of PNG and the Pacific"
CAMPUS_NAMES = {"waigani": "Waigani", "taurama": "Taurama", "open-college": "Open College"}


# ---------- Markdown (the small subset the content uses) ----------

def inline(text: str) -> str:
    out = html.escape(text, quote=False)
    out = re.sub(r"`([^`]+)`", r"<code>\1</code>", out)
    out = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", out)
    out = re.sub(r"(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])", r"<em>\1</em>", out)

    def link(m):
        url = html.unescape(m.group(2))
        if not url.startswith(("https://", "mailto:", "tel:")):
            return m.group(1)
        return f'<a href="{html.escape(url)}" target="_blank" rel="noopener">{m.group(1)}</a>'
    return re.sub(r"\[([^\]]+)\]\(([^)\s]+)\)", link, out)


def markdown(text: str) -> str:
    lines = text.strip().splitlines()
    out, i = [], 0
    while i < len(lines):
        line = lines[i].rstrip()
        if not line.strip():
            i += 1
            continue
        if m := re.match(r"^(#{1,4})\s+(.*)", line):
            level = min(len(m.group(1)) + 1, 4) if len(m.group(1)) == 1 else min(len(m.group(1)), 4)
            out.append(f"<h{level}>{inline(m.group(2))}</h{level}>")
            i += 1
        elif line.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].startswith("|"):
                rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                i += 1
            head, body = rows[0], [r for r in rows[1:] if not all(re.fullmatch(r":?-+:?", c) for c in r)]
            out.append('<div class="table"><table><thead><tr>' + "".join(f"<th>{inline(c)}</th>" for c in head)
                       + "</tr></thead><tbody>" + "".join(
                           "<tr>" + "".join(f"<td>{inline(c)}</td>" for c in r) + "</tr>" for r in body)
                       + "</tbody></table></div>")
        elif re.match(r"^(\d+\.|[-*])\s", line):
            ordered = bool(re.match(r"^\d+\.", line))
            items = []
            while i < len(lines) and re.match(r"^(\d+\.|[-*])\s", lines[i]):
                items.append(re.sub(r"^(\d+\.|[-*])\s+", "", lines[i].rstrip()))
                i += 1
            tag = "ol" if ordered else "ul"
            out.append(f"<{tag}>" + "".join(f"<li>{inline(x)}</li>" for x in items) + f"</{tag}>")
        elif line.startswith(">"):
            quote = []
            while i < len(lines) and lines[i].startswith(">"):
                quote.append(lines[i].lstrip(">").strip())
                i += 1
            out.append(f"<blockquote><p>{inline(' '.join(quote))}</p></blockquote>")
        else:
            para = []
            while i < len(lines) and lines[i].strip() and not re.match(r"^(#|\||>|\d+\.\s|[-*]\s)", lines[i]):
                para.append(lines[i].strip())
                i += 1
            out.append(f"<p>{inline(' '.join(para))}</p>")
    return "\n".join(out)


def plain(md: str) -> str:
    text = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", md)
    text = re.sub(r"[#*>`|]", " ", text)
    return re.sub(r"\s+", " ", text).strip()


# ---------- Page shell ----------

NAV = [("", "Home"), ("browse/", "Browse"), ("help/", "Get help"), ("saved/", "Saved")]


def page(path: str, title: str, body: str, description: str = "", nav: str = "") -> tuple[str, str]:
    depth = path.count("/")
    root = "../" * depth or "./"
    full_title = APP_NAME if not title else f"{title} · {APP_NAME}"
    nav_html = "".join(
        f'<a href="{root}{href}"{" aria-current=page" if label == nav else ""}>{label}</a>' for href, label in NAV)
    doc = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(full_title)}</title>
<meta name="description" content="{html.escape(description or 'Help with UPNG Wi-Fi, internet, student email, logins, ID cards and computer repairs.')}">
<meta name="theme-color" content="#0E3A5C">
<link rel="manifest" href="{root}manifest.webmanifest">
<link rel="icon" href="{root}icon.svg" type="image/svg+xml">
<link rel="stylesheet" href="{root}site.css">
<script src="{root}app.js" defer></script>
</head>
<body data-root="{root}">
<a class="skip" href="#main">Skip to content</a>
<header class="top">
 <a class="brand" href="{root}"><span class="mark">UPNG</span> ICT Services</a>
 <form class="top-search" action="{root}search/" role="search"><input type="search" name="q" placeholder="Search Wi-Fi, email, ID cards…" aria-label="Search"></form>
</header>
<nav class="tabs" aria-label="Main">{nav_html}</nav>
<p class="offline" hidden>Offline · showing information saved on this device</p>
<main id="main">
{body}
</main>
<footer>
 <p>Official UPNG notices always take priority over anything on this site.</p>
 <p class="motto">{MOTTO}</p>
 <p><a href="{root}settings/">Settings</a> · <a href="{root}about/">About</a> · <a href="{root}privacy/">Privacy</a></p>
</footer>
</body>
</html>
"""
    return path + "index.html" if path.endswith("/") or not path else path, doc


def host(url: str) -> str:
    return re.sub(r"^https?://([^/]+).*", r"\1", url)


def size(n) -> str:
    return f"{n / 1024 / 1024:.1f} MB" if n >= 1024 * 1024 else f"{max(1, round(n / 1024))} KB"


def link_row(link: dict, root: str, guides: dict) -> str:
    camp = " ".join(link.get("campuses", []))
    meta = host(link["url"])
    if link.get("fileType"):
        meta = f"{link['fileType'].upper()}" + (f", {size(link['sizeBytes'])}" if link.get("sizeBytes") else "") + f" · {meta}"
    login = ""
    if link.get("loginGuide") in guides:
        login = f' <a class="small" href="{root}guides/{link["loginGuide"]}/">How to sign in</a>'
    return (f'<li class="row" data-campuses="{camp}"><a href="{html.escape(link["url"])}" target="_blank" rel="noopener">'
            f'<strong>{html.escape(link["title"])}</strong></a><span class="muted">{html.escape(link.get("description", ""))}</span>'
            f'<span class="host">{html.escape(meta)} ↗</span>{login}</li>')


def contact_card(x: dict, root: str) -> str:
    parts = [f'<h3>{html.escape(x["name"])}</h3>']
    if x.get("summary"):
        parts.append(f'<p>{html.escape(x["summary"])}</p>')
    if x.get("phones"):
        parts.append('<p class="actions">' + " ".join(
            f'<a class="btn" href="tel:{p.replace(" ", "")}">Call {html.escape(p)}</a>' for p in x["phones"]) + "</p>")
    if x.get("emails"):
        parts.append('<p class="actions">' + " ".join(
            f'<a class="btn ghost" href="mailto:{html.escape(e)}">Email {html.escape(e)}</a>' for e in x["emails"]) + "</p>")
    for h in x.get("hours", []):
        parts.append(f'<p class="muted">{html.escape(h)}</p>')
    if x.get("location"):
        parts.append(f'<p class="muted">{html.escape(x["location"])}</p>')
    if x.get("note"):
        parts.append(f'<p class="note">{html.escape(x["note"])}</p>')
    if x.get("guide"):
        parts.append(f'<p><a href="{root}guides/{x["guide"]}/">Read the guide</a></p>')
    if x.get("source"):
        checked = f', checked {x["reviewedAt"]}' if x.get("reviewedAt") else ""
        parts.append(f'<p class="small muted">Source: <a href="{html.escape(x["source"])}" target="_blank" rel="noopener">{host(x["source"])}</a>{checked}</p>')
    cls = "card urgent" if x.get("urgent") else "card"
    return f'<article class="{cls}">' + "".join(parts) + "</article>"


def faq_item(f: dict) -> str:
    return (f'<details class="faq" data-topic="{f["topic"]}"><summary>{html.escape(f["question"])}</summary>'
            f'<div>{markdown(f["answer"])}</div></details>')


def guide_row(g: dict, root: str) -> str:
    return (f'<li class="row"><a href="{root}guides/{g["slug"]}/"><strong>{html.escape(g["title"])}</strong></a>'
            f'<span class="muted">{html.escape(g.get("summary", ""))}</span></li>')


# ---------- Build ----------

def build() -> None:
    c = build_seed.load()
    build_seed.validate(c)
    topics = sorted(c["topics"], key=lambda t: t.get("order", 0))
    guides = {g["slug"]: g for g in c["guides"]}
    links = {x["id"]: x for x in c["links"]}
    contacts = {x["id"]: x for x in c["contacts"]}
    systems = sorted([x for x in c["links"] if x.get("system")], key=lambda x: x.get("order", 0))
    checklist = sorted(c["checklist"], key=lambda x: x.get("order", 0))
    dates = sorted(c["dates"], key=lambda d: d["start"])
    pages: dict[str, str] = {}

    def add(path, title, body, description="", nav=""):
        file, doc = page(path, title, body, description, nav)
        pages[file] = doc

    # Home
    r = "./"
    popular = [g for g in c["guides"] if g.get("popular")]
    date_items = "".join(
        f'<li class="row date" data-start="{d["start"]}" data-end="{d.get("end", d["start"])}" hidden><strong>{html.escape(d["title"])}</strong>'
        f'<span class="muted">{d["start"]}{" to " + d["end"] if d.get("end") else ""}</span></li>' for d in dates)
    add("", "", f"""
<section class="hero">
 <h1>UPNG ICT Services</h1>
 <p>Help with Wi-Fi and internet, student email, logins, your student ID card and computer repairs. Works without a connection once you've visited.</p>
 <form action="search/" role="search" class="big-search"><input type="search" name="q" placeholder="Search Wi-Fi, email, ID cards and more" aria-label="Search"><button>Search</button></form>
</section>
<a class="card help-now" href="help/"><strong>Get help now</strong><span>ICT Division, security, emergencies</span></a>
<section class="right-now" hidden><h2>Right now</h2><ul class="list">{date_items}</ul></section>
<section><h2>What do you need help with?</h2><ul class="grid">{''.join(f'<li><a class="tile" href="topics/{t["slug"]}/"><strong>{html.escape(t["title"])}</strong><span>{html.escape(t.get("summary", ""))}</span></a></li>' for t in topics)}</ul></section>
<section><h2>Your systems</h2><p class="muted campus-label"></p><ul class="list systems">{''.join(link_row(x, r, guides) for x in systems)}</ul></section>
<section class="card checklist-card"><h2>ICT setup checklist</h2><p class="progress" data-total="{len(checklist)}">{len(checklist)} steps</p><p><a class="btn" href="checklist/">Open the checklist</a></p></section>
<section><h2>Popular right now</h2><ul class="list">{''.join(guide_row(g, r) for g in popular)}</ul></section>
""")

    # Browse
    r = "../"
    add("browse/", "Browse", f"""
<h1>Browse</h1>
<ul class="grid">{''.join(f'<li><a class="tile" href="{r}topics/{t["slug"]}/"><strong>{html.escape(t["title"])}</strong><span>{html.escape(t.get("summary", ""))}</span></a></li>' for t in topics)}</ul>
<ul class="list">
 <li class="row"><a href="{r}systems/"><strong>All UPNG systems</strong></a><span class="muted">Student email, Student Portal, Moodle</span></li>
 <li class="row"><a href="{r}help/#contacts"><strong>ICT contacts</strong></a><span class="muted">Phone numbers and who to ask</span></li>
 <li class="row"><a href="{r}checklist/"><strong>ICT setup checklist</strong></a><span class="muted">Get your accounts, Wi-Fi and ID card sorted</span></li>
 <li class="row"><a href="{r}faqs/"><strong>All questions</strong></a><span class="muted">Common questions, answered</span></li>
 <li class="row"><a href="{r}dates/"><strong>Dates</strong></a><span class="muted">Service changes and key ICT dates</span></li>
</ul>""", nav="Browse")

    # Topics
    r = "../../"
    for t in topics:
        tg = [g for g in c["guides"] if g["topic"] == t["slug"]]
        tf = [f for f in c["faqs"] if f["topic"] == t["slug"]]
        tc = [x for x in c["contacts"] if x.get("topic") == t["slug"]]
        tl = sorted([x for x in c["links"] if x.get("topic") == t["slug"]], key=lambda x: x.get("order", 0))
        body = f'<p class="crumb"><a href="{r}browse/">Browse</a></p><h1>{html.escape(t["title"])}</h1><p class="lead">{html.escape(t.get("summary", ""))}</p>'
        if tg:
            body += f'<h2>Guides</h2><ul class="list">{"".join(guide_row(g, r) for g in tg)}</ul>'
        if tf:
            body += f'<h2>Questions</h2>{"".join(faq_item(f) for f in tf)}'
        if tc:
            body += f'<h2>Who can help</h2>{"".join(contact_card(x, r) for x in tc)}'
        if tl:
            body += f'<h2>Official links</h2><ul class="list">{"".join(link_row(x, r, guides) for x in tl)}</ul>'
        if not (tg or tf or tc or tl):
            body += '<div class="card"><h2>Coming soon</h2><p>There are no guides here yet. Until there are, check the ICT page on the UPNG website.</p></div>'
        add(f"topics/{t['slug']}/", t["title"], body, t.get("summary", ""), nav="Browse")

    # Guides
    topic_names = {t["slug"]: t["title"] for t in topics}
    for g in c["guides"]:
        gl = [links[i] for i in g.get("links", []) if i in links]
        gc = [contacts[i] for i in g.get("contacts", []) if i in contacts]
        rel = [guides[i] for i in g.get("related", []) if i in guides]
        owner = g.get("owner") or "the university"
        body = f"""<p class="crumb"><a href="{r}topics/{g['topic']}/">{html.escape(topic_names.get(g['topic'], 'Browse'))}</a></p>
<article class="guide" data-slug="{g['slug']}" data-title="{html.escape(g['title'])}" data-review-due="{g.get('reviewDue', '')}" data-owner="{html.escape(owner)}">
<h1>{html.escape(g['title'])}</h1>
<p class="stale note" hidden></p>
<div class="actions"><button class="btn ghost save" type="button" aria-pressed="false">Save guide</button><button class="btn ghost share" type="button">Share guide</button></div>
<aside class="in-short"><h2>In short</h2><p>{inline(g['inShort'])}</p></aside>
<div class="body">{markdown(g['body'])}</div>
"""
        if gl:
            body += f'<h2>Forms and links</h2><ul class="list">{"".join(link_row(x, r, guides) for x in gl)}</ul>'
        if gc:
            body += f'<h2>Who can help</h2>{"".join(contact_card(x, r) for x in gc)}'
        body += f'<p class="small muted">From {html.escape(owner)} · Checked {g["reviewedAt"]}' + (
            f' · Review due {g["reviewDue"]}' if g.get("reviewDue") else "") + "</p>"
        body += '<p class="small muted">If anything here differs from an official UPNG notice, follow the notice.</p>'
        if rel:
            body += f'<h2>Related guides</h2><ul class="list">{"".join(guide_row(x, r) for x in rel)}</ul>'
        body += "</article>"
        add(f"guides/{g['slug']}/", g["title"], body, g["inShort"], nav="Browse")

    # Help and contacts
    r = "../"
    urgent = sorted([x for x in c["contacts"] if x.get("urgent")], key=lambda x: x.get("order", 0))
    others = sorted([x for x in c["contacts"] if not x.get("urgent")], key=lambda x: x.get("order", 0))
    add("help/", "Get help now", f"""
<h1>Get help now</h1>
<p class="lead">For ICT problems, contact the ICT Division. If you or someone else is in danger, call for help now. Tap a number to call.</p>
{''.join(contact_card(x, r) for x in urgent)}
<h2 id="contacts">Other contacts</h2>
{''.join(contact_card(x, r) for x in others) or '<p class="muted">All contacts are listed above.</p>'}
<p><a href="{r}guides/reporting-an-ict-problem/">How to report an ICT problem</a></p>""", nav="Get help")

    # Systems
    add("systems/", "UPNG systems", f"""<h1>UPNG systems</h1>
<p class="lead">These open the real UPNG and Google sites, so you can check the address before you type a password. This site never asks for your passwords.</p>
<p class="muted campus-label"></p>
<ul class="list systems">{''.join(link_row(x, r, guides) for x in systems)}</ul>""", nav="Browse")

    # FAQs
    chips = '<button class="chip" type="button" data-filter="" aria-pressed="true">All</button>' + "".join(
        f'<button class="chip" type="button" data-filter="{t["slug"]}" aria-pressed="false">{html.escape(t["title"])}</button>'
        for t in topics if any(f["topic"] == t["slug"] for f in c["faqs"]))
    add("faqs/", "Questions", f'<h1>Questions</h1><div class="chips">{chips}</div><div class="faqs">{"".join(faq_item(f) for f in c["faqs"])}</div>', nav="Browse")

    # Checklist
    items = "".join(
        f'<li><label><input type="checkbox" data-id="{x["id"]}"> {html.escape(x["title"])}</label>'
        + (f' <a class="small" href="{r}guides/{x["guide"]}/">How to do this</a>' if x.get("guide") else f' <a class="small" href="{r}help/">Open Get help now</a>')
        + "</li>" for x in checklist)
    add("checklist/", "ICT setup checklist", f"""<h1>ICT setup checklist</h1>
<p class="lead">Work through these steps to get set up with UPNG ICT services. Your ticks stay on this device.</p>
<p class="progress" data-total="{len(checklist)}"></p>
<ul class="checklist">{items}</ul>""", nav="Saved")

    # Dates
    dl = "".join(
        f'<li class="row date-all" data-end="{d.get("end", d["start"])}"><strong>{html.escape(d["title"])}</strong>'
        f'<span class="muted">{d["start"]}{" to " + d["end"] if d.get("end") else ""}</span>'
        + (f'<span>{html.escape(d["detail"])}</span>' if d.get("detail") else "")
        + (f'<a href="{html.escape(d["source"])}" target="_blank" rel="noopener">Open the official notice</a>' if d.get("source") else "")
        + "</li>" for d in dates)
    empty = '' if dates else f'<div class="card"><h2>No upcoming dates yet</h2><p>Dates appear here once UPNG publishes them. Until then, check the Announcements page.</p><p><a class="btn" href="https://www.upng.ac.pg/announcements" target="_blank" rel="noopener">Open UPNG announcements</a></p></div>'
    add("dates/", "Dates", f'<h1>Dates</h1><p class="lead">Service changes, outages and key ICT dates from official UPNG notices. Dates can change, so check the notice before you act.</p>{empty}<ul class="list">{dl}</ul>', nav="Browse")

    # Saved, search (filled in by app.js)
    add("saved/", "Saved", f"""<h1>Saved</h1>
<ul class="list saved-list"></ul>
<div class="card saved-empty" hidden><h2>Nothing saved yet</h2><p>Tap <strong>Save guide</strong> on any guide to keep it here. Saved guides work without a connection.</p></div>
<p><a class="btn ghost" href="{r}checklist/">ICT setup checklist</a></p>""", nav="Saved")
    add("search/", "Search", f"""<h1>Search</h1>
<form role="search" class="big-search"><input type="search" name="q" id="q" placeholder="Search Wi-Fi, email, ID cards and more" aria-label="Search" autofocus><button>Search</button></form>
<div class="results" aria-live="polite"></div>
<noscript><p>Search needs JavaScript. You can still <a href="{r}browse/">browse every guide</a>.</p></noscript>""")

    # Settings, about, privacy
    campus_opts = "".join(
        f'<label class="radio"><input type="radio" name="campus" value="{k}"> {v}</label>' for k, v in CAMPUS_NAMES.items())
    add("settings/", "Settings", f"""<h1>Settings</h1>
<section class="card"><h2>Your campus</h2><p class="muted">Used to show the right Moodle site. Stored only on this device.</p>
<form class="campus-form"><label class="radio"><input type="radio" name="campus" value=""> Not set (show all)</label>{campus_opts}</form></section>
<section class="card"><h2>Information on this site</h2><p class="muted">Built {pages_built_at()}. Visit while online to get the latest version.</p></section>
<section class="card"><h2>Report a problem</h2><p>Tell us if something here is wrong or missing.</p><p><a class="btn ghost" href="https://www.upng.ac.pg/" target="_blank" rel="noopener">Open the UPNG website</a></p></section>""")
    add("about/", "About", f"""<h1>About this site</h1>
<p><strong>UPNG ICT Services</strong> is the ICT help site of the University of Papua New Guinea.</p>
<p class="motto">{MOTTO}</p>
<p>It helps you sort out Wi-Fi and internet, student email, logins and passwords, your student ID card and computer repairs, and reach the ICT Division quickly, even without a connection.</p>
<h2>How it works</h2>
<ul><li>Pages are saved on your device after your first visit, so they work offline. You can also install it from your browser's menu.</li>
<li>Every guide shows who it comes from and when it was last checked. Pages past their review date are marked.</li>
<li>UPNG systems open on their real sites. This site never asks for your passwords.</li>
<li>Official notices on the UPNG website always take priority.</li></ul>""")
    add("privacy/", "Privacy", """<h1>Privacy</h1>
<p><strong>Short version: this site doesn't collect personal information.</strong></p>
<ul><li>You don't need an account.</li>
<li>Your campus, saved guides and checklist ticks are stored only in your browser on this device. They are never sent anywhere.</li>
<li>There are no analytics or advertising trackers. Like any website, the host sees your IP address when you load a page.</li>
<li>Links to UPNG systems open on those sites. What happens there is covered by <a href="https://upng.ac.pg/images/documents/UPNG_Privacy_Policy.pdf" target="_blank" rel="noopener">UPNG's online privacy policy</a>.</li></ul>""")

    pages["404.html"] = page("404/", "Not found", '<h1>Page not found</h1><p>It may have been removed or renamed. <a href="./">Go to Home</a>.</p>')[1].replace('data-root="../"', 'data-root="./"').replace('="../', '="./')

    # Search index: guides, questions, contacts and links
    index = []
    for g in c["guides"]:
        index.append({"k": "Guide", "u": f"guides/{g['slug']}/", "t": g["title"], "s": g.get("summary", ""),
                      "w": " ".join(g.get("keywords", [])), "x": plain(g["inShort"] + " " + g["body"]), "slug": g["slug"]})
    for f in c["faqs"]:
        index.append({"k": "Question", "u": f"topics/{f['topic']}/", "t": f["question"], "s": plain(f["answer"])[:160],
                      "w": "", "x": plain(f["answer"])})
    for x in c["contacts"]:
        index.append({"k": "Contact", "u": "help/", "t": x["name"], "s": x.get("summary", ""), "w": " ".join(x.get("phones", [])), "x": x.get("note", "")})
    for x in c["links"]:
        index.append({"k": "Link", "u": x["url"], "t": x["title"], "s": x.get("description", ""), "w": host(x["url"]), "x": "", "ext": True})
    for t in topics:
        index.append({"k": "Task group", "u": f"topics/{t['slug']}/", "t": t["title"], "s": t.get("summary", ""), "w": "", "x": ""})

    # Write
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    for name, doc in pages.items():
        dest = OUT / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(doc, encoding="utf-8")
    (OUT / "search-index.json").write_text(json.dumps(index, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    for f in STATIC.iterdir():
        if f.name != "sw.js":
            shutil.copy(f, OUT / f.name)

    # Precache every page and asset. Pages are cached under their folder URL ("guides/x/").
    built = sorted(p for p in OUT.rglob("*") if p.is_file())
    digest = hashlib.sha256()
    for p in built:
        digest.update(p.read_bytes())
    version = digest.hexdigest()[:12]
    files = [(str(p.relative_to(OUT))[:-len("index.html")] or "./") if p.name == "index.html" else str(p.relative_to(OUT))
             for p in built]
    sw = (STATIC / "sw.js").read_text(encoding="utf-8")
    sw = sw.replace("__VERSION__", version).replace("__FILES__", json.dumps(files))
    (OUT / "sw.js").write_text(sw, encoding="utf-8")
    total = sum(p.stat().st_size for p in OUT.rglob("*") if p.is_file())
    print(f"Wrote {OUT.relative_to(ROOT)}: {len(pages)} pages, {len(index)} search entries, {total / 1024:.0f} KB total")


_BUILT = None


def pages_built_at() -> str:
    global _BUILT
    if _BUILT is None:
        from datetime import date
        _BUILT = date.today().isoformat()
    return _BUILT


if __name__ == "__main__":
    build()
