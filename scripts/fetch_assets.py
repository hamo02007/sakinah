#!/usr/bin/env python3
"""يجهّز ملفات سكينة الثابتة وقت البناء: نص المصحف، والخطوط، وأصوات الأذان.
- المصحف والخطوط إلزامية: لو فشل تحميلها البناء يقف برسالة واضحة.
- أصوات الأذان اختيارية: لو مصدر وقع، التطبيق بيحاول يحمّلها من جوه بنفس المصادر.
"""
import json, os, sys, time, urllib.parse, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
UA = {"User-Agent": "Mozilla/5.0 (SakinaBuild; +https://github.com)"}


def get(url, tries=4, timeout=90):
    last = None
    for i in range(tries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.read()
        except Exception as e:  # noqa
            last = e
            time.sleep(3 * (i + 1))
    raise RuntimeError(f"failed {url}: {last}")


def is_mp3(b):
    return len(b) > 200_000 and (b[:3] == b"ID3" or (b[0] == 0xFF and (b[1] & 0xE0) == 0xE0))


def quran():
    out_dir = os.path.join(ASSETS, "quran")
    os.makedirs(out_dir, exist_ok=True)
    data = json.loads(get("https://api.alquran.cloud/v1/quran/quran-uthmani", timeout=180).decode("utf-8"))
    surahs = data["data"]["surahs"]
    rows, meta, stripped = [], [], 0
    for s in surahs:
        sn = int(s["number"])
        meta.append(f'{sn}\t{s["name"]}\t{s["revelationType"]}\t{len(s["ayahs"])}\t{s["ayahs"][0]["page"]}')
        for a in s["ayahs"]:
            text = a["text"].replace("\t", " ").replace("\n", " ").strip()
            if sn not in (1, 9) and int(a["numberInSurah"]) == 1:
                w = text.split(" ")
                if len(w) > 4 and ("سْمِ" in w[0] or "سۡمِ" in w[0]):
                    text = " ".join(w[4:]).strip()
                    stripped += 1
            rows.append(f'{sn}\t{a["numberInSurah"]}\t{a["page"]}\t{a["juz"]}\t{a["hizbQuarter"]}\t{text}')
    pages = max(int(r.split("\t")[2]) for r in rows)
    print(f"quran: surahs={len(surahs)} ayahs={len(rows)} pages={pages} bismillah_stripped={stripped}")
    assert len(surahs) == 114, "عدد السور غلط"
    assert len(rows) == 6236, "عدد الآيات غلط"
    assert pages == 604, "عدد الصفحات غلط"
    with open(os.path.join(out_dir, "ayahs.tsv"), "w", encoding="utf-8") as f:
        f.write("\n".join(rows))
    with open(os.path.join(out_dir, "surahs.tsv"), "w", encoding="utf-8") as f:
        f.write("\n".join(meta))


FONTS = {
    "AmiriQuran-Regular.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/amiriquran/AmiriQuran-Regular.ttf",
    "IBMPlexSansArabic-Regular.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/ibmplexsansarabic/IBMPlexSansArabic-Regular.ttf",
    "IBMPlexSansArabic-Medium.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/ibmplexsansarabic/IBMPlexSansArabic-Medium.ttf",
    "IBMPlexSansArabic-SemiBold.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/ibmplexsansarabic/IBMPlexSansArabic-SemiBold.ttf",
    "IBMPlexSansArabic-Bold.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/ibmplexsansarabic/IBMPlexSansArabic-Bold.ttf",
}
OPTIONAL_FONTS = {
    "Inter.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/inter/Inter%5Bopsz,wght%5D.ttf",
}


def fonts():
    d = os.path.join(ASSETS, "fonts")
    os.makedirs(d, exist_ok=True)
    for name, url in FONTS.items():
        b = get(url)
        assert len(b) > 20_000, f"font too small {name}"
        open(os.path.join(d, name), "wb").write(b)
        print(f"font ok: {name} {len(b)//1024}KB")
    for name, url in OPTIONAL_FONTS.items():
        try:
            b = get(url)
            open(os.path.join(d, name), "wb").write(b)
            print(f"font ok: {name} {len(b)//1024}KB")
        except Exception as e:
            print(f"::warning::optional font {name} skipped: {e}")


def archive_mp3(identifier):
    meta = json.loads(get(f"https://archive.org/metadata/{identifier}").decode("utf-8"))
    files = [f["name"] for f in meta.get("files", []) if f.get("name", "").lower().endswith(".mp3")]
    if not files:
        raise RuntimeError("no mp3 in item")
    return f"https://archive.org/download/{identifier}/{urllib.parse.quote(files[0])}"


ADHAN = {
    "islam_sobhy": [("archive", "203.-mp-3")],
    "abdulbasit": [
        ("archive", "6Janop"),
        ("url", "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/"
                + urllib.parse.quote("Abdulbasit_Abdusamad_1_-_Egypt_ (عبد_الباسط_عبد_الصمد_-_مصر).mp3")),
    ],
}


def adhans():
    d = os.path.join(ASSETS, "adhan")
    os.makedirs(d, exist_ok=True)
    for key, sources in ADHAN.items():
        ok = False
        for kind, val in sources:
            try:
                url = archive_mp3(val) if kind == "archive" else val
                b = get(url)
                if not is_mp3(b):
                    raise RuntimeError(f"not a valid mp3 ({len(b)} bytes)")
                open(os.path.join(d, f"{key}.mp3"), "wb").write(b)
                print(f"adhan ok: {key} <- {url} ({len(b)//1024}KB)")
                ok = True
                break
            except Exception as e:
                print(f"::warning::adhan {key} source failed: {e}")
        if not ok:
            print(f"::warning::adhan {key} not bundled; app will try to download it at runtime")


if __name__ == "__main__":
    quran()
    fonts()
    adhans()
    print("assets ready")
