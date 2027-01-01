"""Builds res/raw/yemen_map.json from geoBoundaries YEM ADM1 (Natural Earth, public domain).
Usage: python tools/build_map.py adm1.geojson
Sea areas are hand-drawn and approximate."""
import json, math, sys

IDS = {"Abyan": "abyan", "Aden": "aden", "'Amran": "amran", "Al Bayda'": "al_bayda", "Ad Dali'": "al_dhale",
       "Dhamar": "dhamar", "Hadramawt": "hadramawt", "Hajjah": "hajjah", "Al Hudaydah": "al_hudaydah", "Ibb": "ibb",
       "Al Jawf": "al_jawf", "Lahij": "lahij", "Ma'rib": "marib", "Al Mahrah": "al_mahrah", "Al Mahwit": "al_mahwit",
       "Raymah": "raymah", "Amanat Al Asimah": "sanaa_city", "Sa'dah": "saadah", "Shabwah": "shabwah",
       "Sana'a": "sanaa", "Socotra": "socotra", "Ta'izz": "taiz"}
SEAS = {
    "red_sea": [(40.9, 17.3), (42.55, 16.9), (42.6, 16.3), (42.5, 15.6), (42.7, 14.9), (42.85, 14.3), (43.05, 13.6),
                (43.15, 13.35), (42.6, 13.3), (41.8, 14.3), (40.9, 15.6)],
    "bab_el_mandeb": [(42.6, 13.3), (43.15, 13.35), (43.45, 12.6), (43.9, 12.1), (43.3, 11.9), (42.6, 12.7)],
    "gulf_of_aden": [(43.9, 12.1), (43.45, 12.6), (44.0, 12.45), (45.0, 12.55), (46.0, 13.15), (47.5, 13.65),
                     (49.0, 13.95), (50.5, 14.75), (52.2, 15.35), (52.9, 16.0), (53.6, 15.0), (53.0, 13.4),
                     (51.0, 12.8), (48.0, 11.7), (45.0, 11.3), (43.9, 11.5)],
}


def simplify(pts, tol):
    if len(pts) < 3:
        return pts
    (ax, ay), (bx, by) = pts[0], pts[-1]
    length = math.hypot(bx - ax, by - ay)
    dist = [abs((bx - ax) * (ay - y) - (ax - x) * (by - ay)) / length if length else math.hypot(x - ax, y - ay)
            for x, y in pts[1:-1]]
    i = max(range(len(dist)), key=dist.__getitem__)
    if dist[i] <= tol:
        return [pts[0], pts[-1]]
    return simplify(pts[:i + 2], tol)[:-1] + simplify(pts[i + 1:], tol)


def area(r):
    return abs(sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(r, r[1:] + r[:1]))) / 2


def centroid(r):
    a = cx = cy = 0.0
    for p, q in zip(r, r[1:] + r[:1]):
        c = p[0] * q[1] - q[0] * p[1]
        a += c
        cx += (p[0] + q[0]) * c
        cy += (p[1] + q[1]) * c
    return (cx / (3 * a), cy / (3 * a))


def entry(rid, rings, sea):
    main = max(rings, key=area)
    label = {"red_sea": (41.8, 15.0), "bab_el_mandeb": (43.1, 12.7), "gulf_of_aden": (47.5, 12.6)}.get(rid) or centroid(main)
    flat = lambda r: [round(v, 3) for p in r for v in p]
    return {"id": rid, "sea": sea, "label": [round(v, 3) for v in label], "rings": [flat(r) for r in rings]}


data = json.load(open(sys.argv[1], encoding="utf-8"))
out = [entry(k, [v], True) for k, v in SEAS.items()]
for f in data["features"]:
    g = f["geometry"]
    polys = g["coordinates"] if g["type"] == "MultiPolygon" else [g["coordinates"]]
    rings = [[tuple(p[:2]) for p in poly[0]] for poly in polys]
    biggest = max(map(area, rings))
    rings = [r for r in rings if area(r) >= min(0.002, biggest)]
    slim = []
    for r in rings:
        half = len(r) // 2  # closed ring: simplify the two halves separately
        s = simplify(r[:half + 1], 0.012)[:-1] + simplify(r[half:], 0.012)[:-1]
        if len(s) >= 3:
            slim.append(s)
    out.append(entry(IDS[f["properties"]["shapeName"]], slim, False))
assert len(out) == 25
json.dump({"regions": out}, open("android/app/src/main/res/raw/yemen_map.json", "w"), separators=(",", ":"))
