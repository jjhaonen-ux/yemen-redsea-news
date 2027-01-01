import datetime as dt, unittest
import aggregator as ag, fcm_sender as fcm

RULES = ag.Rules()
NOW = dt.datetime(2027, 1, 1, 6, 0, tzinfo=dt.timezone.utc)


def item(title, url="https://x.test/1", mins=10, source="A"):
    return {"title": title, "summary": "", "source": source, "url": url, "image": "",
            "published": NOW - dt.timedelta(minutes=mins)}


def feed(*pairs, previous=None):
    return ag.build([({"name": "A", "yemen": True}, list(pairs), {})], previous or {}, RULES, NOW)


class Backend(unittest.TestCase):
    def test_regions(self):
        for title, want in [("هجوم على سفينة في خليج عدن", "gulf_of_aden"), ("قصف حوثي على مأرب", "marib"),
                            ("انفجار بالحديدة", "al_hudaydah"), ("اشتباكات في تعز", "taiz"),
                            ("اشتباكات وقتلى", ""), ("الجيش يعلن بحجة التدريب", "")]:
            r = RULES.region(title, "")
            self.assertEqual(r["id"] if r else "", want, title)

    def test_filter(self):
        f = feed(item("مباراة المنتخب اليمني"), item("اشتباكات في تعز", "https://x.test/2"))
        self.assertEqual([a["region_id"] for a in f["articles"]], ["taiz"])

    def test_merge_and_breaking(self):
        f = feed(item("قصف حوثي يستهدف أحياء سكنية في مدينة تعز", "https://x.test/1", 30, "A"),
                 item("قصف حوثي يستهدف الأحياء السكنية بمدينة تعز", "https://x.test/2", 5, "B"))
        self.assertEqual(len(f["articles"]), 1)
        a = f["articles"][0]
        self.assertEqual((a["urgency"], a["related_sources"][0]["source"]), ("breaking", "B"))
        self.assertEqual(f["region_stats_24h"], {"taiz": 1})
        again = feed(item("قصف حوثي يستهدف أحياء سكنية في مدينة تعز", "https://x.test/1", 30), previous=f)
        self.assertEqual(again["articles"][0]["id"], a["id"])
        self.assertEqual(len(again["articles"]), 1)
        self.assertEqual(len(fcm.pending(f, {}, NOW)), 1)
        self.assertEqual(fcm.pending(f, {a["id"]: {"urls": []}}, NOW), [])
        self.assertEqual(fcm.condition(a), "'breaking_all' in topics || 'region_taiz' in topics")

    def test_unsafe_urls(self):
        self.assertEqual(ag.safe_url("javascript:alert(1)"), "")


if __name__ == "__main__":
    unittest.main()
