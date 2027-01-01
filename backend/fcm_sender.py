#!/usr/bin/env python3
"""Sends FCM topic messages for new breaking news. Does nothing until FIREBASE_SERVICE_ACCOUNT is set."""
import argparse, datetime as dt, json, os, sys
from pathlib import Path

MAX_PER_RUN = 3
SEA = {"red_sea", "bab_el_mandeb", "gulf_of_aden"}


def pending(feed, sent, now):
    out = []
    for a in feed.get("articles", []):
        age = now - dt.datetime.strptime(a["published_at"], "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=dt.timezone.utc)
        urls = [a["url"]] + [r["url"] for r in a.get("related_sources", [])]
        if a["urgency"] == "breaking" and age <= dt.timedelta(hours=2) and a["id"] not in sent \
                and not any(u in v.get("urls", []) for v in sent.values() for u in urls):
            out.append(a)
    return out[:MAX_PER_RUN]


def condition(article):
    """One condition per message, so a phone subscribed to both topics is notified once."""
    topics = ["breaking_all"] + ([f"region_{article['region_id']}"] if article["region_id"] else [])
    return " || ".join(f"'{t}' in topics" for t in topics)


def init():
    raw = os.environ.get("FIREBASE_SERVICE_ACCOUNT", "").strip()
    if not raw:
        return None
    import firebase_admin
    from firebase_admin import credentials, messaging
    firebase_admin.initialize_app(credentials.Certificate(json.loads(raw)))
    return messaging


def message(messaging, a, cond):
    data = {"id": a["id"], "title": a["title"], "source": a["source"], "url": a["url"],
            "region_id": a["region_id"], "region_name": a["region_name"], "published_at": a.get("published_at", ""),
            "channel": "sea" if a["region_id"] in SEA else "front"}
    return messaging.Message(data={k: str(v)[:500] for k, v in data.items()}, condition=cond,
                             android=messaging.AndroidConfig(priority="high", ttl=dt.timedelta(hours=2)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default="docs")
    ap.add_argument("--test", action="store_true", help="send one test message to breaking_all")
    args = ap.parse_args()
    messaging = init()
    if messaging is None:
        print("FCM skipped: FIREBASE_SERVICE_ACCOUNT secret is not set")
        return
    if args.test:
        fake = {"id": "test", "title": "رسالة تجريبية", "source": "الاختبار", "url": "https://github.com",
                "region_id": "", "region_name": ""}
        print("sent", messaging.send(message(messaging, fake, condition(fake))))
        return
    out = Path(args.out)
    now = dt.datetime.now(dt.timezone.utc)
    feed = json.loads((out / "feed.json").read_text(encoding="utf-8"))
    log = out / "sent_alerts.json"
    sent = json.loads(log.read_text(encoding="utf-8")) if log.exists() else {}
    failed = 0
    for a in pending(feed, sent, now):
        try:
            messaging.send(message(messaging, a, condition(a)))
        except Exception as exc:
            failed += 1
            print("send failed:", type(exc).__name__, exc)
            continue
        sent[a["id"]] = {"at": now.isoformat(timespec="seconds"),
                         "urls": [a["url"]] + [r["url"] for r in a["related_sources"]]}
        print("sent", a["id"])
    cutoff = (now - dt.timedelta(days=4)).isoformat(timespec="seconds")
    log.write_text(json.dumps({k: v for k, v in sent.items() if v["at"] > cutoff}), encoding="utf-8")
    if failed:
        sys.exit(1)


if __name__ == "__main__":
    main()
