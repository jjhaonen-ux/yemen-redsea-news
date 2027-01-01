#!/usr/bin/env python3
"""Builds feed.json / status.json from public news feeds. Standard library only."""
import argparse, concurrent.futures as cf, datetime as dt, email.utils, hashlib, html, json, re, sys, time
import urllib.parse, urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).parent
UA = "Mozilla/5.0 (compatible; YemenNewsAggregator/1.0)"
TIMEOUT, MAX_BYTES = 8, 3_000_000
MAX_ARTICLES, KEEP_HOURS = 250, 72
UTC = dt.timezone.utc
AR = "\u0621-\u064a"


def normalize(text):
    text = re.sub(r"[\u064b-\u065f\u0670\u0640]", "", text or "")
    return text.translate(str.maketrans("أإآٱىةؤئ", "ااااي" + "هوي")).lower()


def term_regex(terms):
    parts = []
    for term in terms:
        words = normalize(term).split()
        first = words[0][2:] if words[0].startswith("ال") and len(words[0]) > 4 else words[0]
        parts.append(r"\s+".join(re.escape(w) for w in [first] + words[1:]))
    # Arabic proclitics: و ف + ب ل ك + ال
    return re.compile(rf"(?<![{AR}a-z])[وف]?(?:[بلك]?ال|لل|[بلك])?(?:{'|'.join(parts)})(?![{AR}a-z])")


class Rules:
    def __init__(self, path=HERE / "rules.json"):
        raw = json.loads(Path(path).read_text(encoding="utf-8"))
        self.regions = [(r, term_regex(r["aliases"])) for r in raw["regions"]]
        for key in ("yemen_terms", "military", "strong", "front", "exclude"):
            setattr(self, key, term_regex(raw[key]))

    def region(self, title, summary):
        """First region named in the title, else in the summary. Sea names are matched first."""
        for text in (normalize(title), normalize(summary)):
            hits = []
            for order, (region, rx) in enumerate(self.regions):
                m = rx.search(text)
                if m:
                    hits.append((0 if region["sea"] else 1, m.start(), order, region))
                    text = text[:m.start()] + " " * (m.end() - m.start()) + text[m.end():]
            if hits:
                return min(hits, key=lambda h: h[:3])[3]
        return None


def clean(text, limit=None):
    text = html.unescape(re.sub(r"<[^>]+>", " ", html.unescape(text or "")))
    text = re.sub(r"\s+", " ", text).strip()
    if limit and len(text) > limit:
        text = text[:limit].rsplit(" ", 1)[0] + "…"
    return text


def safe_url(url, base=""):
    url = (url or "").strip()
    if not url:
        return ""
    url = urllib.parse.urljoin(base, url)
    if not url.lower().startswith(("http://", "https://")):
        return ""
    return urllib.parse.quote(url, safe=":/?&=#%+,;@!$'()*-._~")


def parse_date(value):
    value = (value or "").strip()
    if not value:
        return None
    for parse in (email.utils.parsedate_to_datetime,
                  lambda v: dt.datetime.fromisoformat(v.replace("Z", "+00:00")),
                  lambda v: dt.datetime.strptime(v, "%Y%m%dT%H%M%SZ")):
        try:
            d = parse(value)
            return (d if d.tzinfo else d.replace(tzinfo=UTC)).astimezone(UTC)
        except (ValueError, TypeError, IndexError):
            pass
    return None


def local(tag):
    return tag.rsplit("}", 1)[-1]


def parse_rss(data, source):
    if b"<!DOCTYPE" in data[:2000] or b"<!ENTITY" in data:
        raise ValueError("not an RSS feed")
    data = data.lstrip(b"\xef\xbb\xbf \r\n\t")
    try:
        root = ET.fromstring(data)
    except ET.ParseError as exc:
        if "unbound prefix" not in str(exc):
            raise
        # Some feeds use media:/content: tags without declaring them; declare them on the root.
        used = set(re.findall(rb"<([A-Za-z][\w-]*):", data)) - set(re.findall(rb"xmlns:([\w-]+)=", data))
        decl = b"".join(b' xmlns:%s="urn:%s"' % (p, p) for p in used)
        root = ET.fromstring(re.sub(rb"<(rss|feed)\b", lambda m: m.group(0) + decl, data, count=1))
    items = []
    for node in root.iter():
        if local(node.tag) not in ("item", "entry"):
            continue
        f, image, origin = {}, "", ""
        for child in node:
            tag = local(child.tag)
            if tag in ("enclosure", "content", "thumbnail") and child.get("url"):
                if not image and not child.get("type", "image").startswith(("audio", "video")):
                    image = child.get("url")
            elif tag == "image" and child.text:
                image = image or child.text.strip()
            elif tag == "source" and child.text:
                origin = child.text.strip()
            elif tag == "link" and child.get("href"):
                f.setdefault("link", child.get("href"))
            elif child.text:
                f.setdefault(tag, child.text)
        body = f.get("description") or f.get("summary") or f.get("encoded") or ""
        if not image:
            m = re.search(r'<img[^>]+src=["\']([^"\']+)', html.unescape(body + f.get("encoded", "")))
            image = m.group(1) if m else ""
        title, name = clean(f.get("title")), source["name"]
        if source.get("google"):
            if origin:
                name = origin
                title = title.removesuffix(" - " + origin)
                if origin.startswith("http"):
                    name = urllib.parse.urlsplit(origin).netloc.removeprefix("www.")
            body = ""
        if "belqees.net" in image and "belqees.netassets" in image:
            image = image.replace("belqees.netassets", "belqees.net/assets")
        if image and not image.startswith(("http", "/")):
            image = "https://" + image
        items.append({"title": title, "summary": clean(body, 220), "source": name,
                      "url": safe_url(f.get("link"), source["url"]),
                      "image": safe_url(image, source["url"]),
                      "published": parse_date(f.get("pubDate") or f.get("published") or f.get("updated") or f.get("date"))})
    return items


def parse_gdelt(data, source):
    return [{"title": clean(a.get("title")), "summary": "", "source": a.get("domain") or source["name"],
             "url": safe_url(a.get("url")), "image": safe_url(a.get("socialimage")),
             "published": parse_date(a.get("seendate"))} for a in json.loads(data).get("articles", [])]


def fetch(source):
    started = time.time()
    status = {"id": source["id"], "name": source["name"], "ok": False, "items": 0}
    try:
        url = urllib.parse.quote(source["url"], safe=":/?&=#%+,")
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=source.get("timeout", TIMEOUT)) as res:
            data = res.read(MAX_BYTES)
        items = (parse_gdelt if source.get("type") == "gdelt" else parse_rss)(data, source)
        status.update(ok=True, items=len(items))
    except Exception as exc:  # one broken source must not stop the run
        items, status["error"] = [], f"{type(exc).__name__}: {exc}"[:160]
    status["ms"] = int((time.time() - started) * 1000)
    return source, items, status


def classify(item, source, rules, now):
    title, summary = item["title"], item["summary"]
    published = item["published"]
    if not title or not item["url"] or not published:
        return None
    published = min(published, now)
    if now - published > dt.timedelta(hours=KEEP_HOURS):
        return None
    text = normalize(f"{title} {summary}")
    if rules.exclude.search(text) or not rules.military.search(text):
        return None
    region = rules.region(title, summary)
    about_yemen = rules.yemen_terms.search(text)
    # Regional/world sources need an explicit Yemen or sea mention; place names alone are ambiguous.
    if not about_yemen and not (region and (region["sea"] or source.get("yemen"))):
        return None
    sea = bool(region and region["sea"])
    category = "البحر الأحمر" if sea else "الجبهات" if rules.front.search(text) else "أمن وعسكر"
    return {"id": hashlib.sha1(item["url"].encode()).hexdigest()[:12], "title": title, "summary": summary,
            "source": item["source"], "url": item["url"], "image": item["image"],
            "published_at": published.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "region_id": region["id"] if region else "", "region_name": region["name"] if region else "",
            "category": category, "urgency": "normal", "related_sources": []}


STOP = {normalize(w) for w in "في من على الى عن مع بعد قبل خلال ان او ما لا هذا هذه التي الذي عاجل".split()}


def tokens(title):
    out = set()
    for w in re.findall(rf"[{AR}a-z0-9]+", normalize(title)):
        w = re.sub(r"^(وال|بال|لل|ال|و)(?=.{3,})", "", w)
        if len(w) > 1 and w not in STOP:
            out.add(w)
    return out


def similar(a, b):
    if min(len(a), len(b)) < 4:
        return a == b
    common = len(a & b)
    return common / min(len(a), len(b)) > 0.6 and common / len(a | b) >= 0.4


def same_outlet(a, b):
    """Google News spells some outlet names differently; don't count them as a second source."""
    a, b = normalize(a), normalize(b)
    return a in b or b in a


def parse_iso(value):
    return dt.datetime.strptime(value, "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=UTC)


def merge(articles):
    """Groups near-identical titles published within 24h; the earliest report is the lead."""
    groups = []
    for art in sorted(articles, key=lambda a: (a["published_at"], a["id"])):
        t, when = tokens(art["title"]), parse_iso(art["published_at"])
        for g in groups:
            lead = g["lead"]
            if when - parse_iso(lead["published_at"]) <= dt.timedelta(hours=24) and (
                    art["url"] in g["urls"] or similar(t, g["tokens"])):
                for extra in [{"source": art["source"], "url": art["url"]}] + art["related_sources"]:
                    if extra["url"] not in g["urls"] and not any(
                            same_outlet(extra["source"], n) for n in
                            [lead["source"]] + [r["source"] for r in lead["related_sources"]]):
                        lead["related_sources"].append(extra)
                        g["urls"].add(extra["url"])
                g["urls"].add(art["url"])
                lead["image"] = lead["image"] or art["image"]
                lead["summary"] = lead["summary"] or art["summary"]
                break
        else:
            art = dict(art, related_sources=list(art["related_sources"]))
            urls = {art["url"]} | {r["url"] for r in art["related_sources"]}
            groups.append({"lead": art, "tokens": t, "urls": urls})
    return sorted((g["lead"] for g in groups), key=lambda a: a["published_at"], reverse=True)


def mark_breaking(articles, rules, now):
    """Breaking = fresh (<2h) and either labelled عاجل, or a strong event confirmed by 2+ sources."""
    for a in articles:
        if a["urgency"] == "breaking":
            continue
        if now - parse_iso(a["published_at"]) > dt.timedelta(hours=2):
            continue
        title = normalize(a["title"])
        if "عاجل" in title or (a["related_sources"] and rules.strong.search(title)):
            a["urgency"] = "breaking"


def region_stats(articles, now):
    stats = {}
    for a in articles:
        if a["region_id"] and now - parse_iso(a["published_at"]) <= dt.timedelta(hours=24):
            stats[a["region_id"]] = stats.get(a["region_id"], 0) + 1
    return dict(sorted(stats.items(), key=lambda kv: -kv[1]))


def build(fetched, previous, rules, now):
    fresh = []
    for source, items, _ in fetched:
        fresh += filter(None, (classify(i, source, rules, now) for i in items))
    old = [a for a in previous.get("articles", []) if now - parse_iso(a["published_at"]) <= dt.timedelta(hours=KEEP_HOURS)]
    # Keep the stored copy of anything already published so ids and timestamps stay stable.
    known = {u for a in old for u in [a["url"]] + [r["url"] for r in a["related_sources"]]}
    articles = merge(old + [a for a in fresh if a["url"] not in known])[:MAX_ARTICLES]
    mark_breaking(articles, rules, now)
    return {"updated_at": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "region_stats_24h": region_stats(articles, now), "articles": articles}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default="docs", help="folder holding feed.json/status.json")
    args = ap.parse_args()
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    try:
        previous = json.loads((out / "feed.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        previous = {}
    sources = json.loads((HERE / "sources.json").read_text(encoding="utf-8"))
    with cf.ThreadPoolExecutor(len(sources)) as pool:
        fetched = list(pool.map(fetch, sources))
    statuses = [s for *_, s in fetched]
    if not any(s["ok"] for s in statuses):
        sys.exit("every source failed; keeping the previous feed")
    now = dt.datetime.now(UTC)
    feed = build(fetched, previous, Rules(), now)
    (out / "feed.json").write_text(json.dumps(feed, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    (out / "status.json").write_text(json.dumps({"updated_at": feed["updated_at"], "articles": len(feed["articles"]),
                                                 "sources": statuses}, ensure_ascii=False, indent=1), encoding="utf-8")
    for s in statuses:
        print(f"{'ok ' if s['ok'] else 'ERR'} {s['id']:<14} {s['items']:>4} {s.get('error', '')}")
    print(f"articles={len(feed['articles'])} stats={feed['region_stats_24h']}")


if __name__ == "__main__":
    main()
