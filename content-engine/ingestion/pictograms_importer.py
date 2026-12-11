"""Fetch and map open-source ARASAAC (CC BY-NC-SA 4.0) & OpenMoji (CC BY-SA 4.0) pictograms."""

from __future__ import annotations

import json
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Dict, Iterable, List, Tuple

ARASAAC_SEARCH_URL = "https://api.arasaac.org/v1/pictograms/en/bestsearch/{query}"
OPENMOJI_JSON_URL = "https://cdn.jsdelivr.net/npm/openmoji@15.1.0/data/openmoji.json"


def _download_json(url: str, dest: Path, timeout: int = 15) -> object:
    if dest.exists() and dest.stat().st_size > 1000:
        return json.loads(dest.read_text(encoding="utf-8"))
    dest.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "TOEIC990-ContentEngine/1.0"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        raw = resp.read().decode("utf-8")
    dest.write_text(raw, encoding="utf-8")
    return json.loads(raw)


def build_openmoji_index(raw_dir: Path) -> Dict[str, str]:
    """Return lowercase keyword/annotation -> OpenMoji hexcode."""
    cache_path = raw_dir / "openmoji.json"
    data = _download_json(OPENMOJI_JSON_URL, cache_path)
    index: Dict[str, str] = {}
    if not isinstance(data, list):
        return index
    for item in data:
        hexcode = (item.get("hexcode") or "").strip().upper()
        if not hexcode or "-" in hexcode:
            continue
        annotation = (item.get("annotation") or "").strip().lower()
        tags = (item.get("tags") or "").strip().lower()
        candidates = []
        if annotation and " " not in annotation:
            candidates.append(annotation)
        for tag in tags.split(","):
            t = tag.strip()
            if t and " " not in t:
                candidates.append(t)
        for c in candidates:
            if c not in index:
                index[c] = hexcode
    return index


def _lemma_variants(lemma: str) -> Iterable[str]:
    w = lemma.strip().lower()
    yield w
    if w.endswith("ies") and len(w) > 4:
        yield w[:-3] + "y"
    if w.endswith("es") and len(w) > 4:
        yield w[:-2]
    if w.endswith("s") and len(w) > 3:
        yield w[:-1]
    if w.endswith("ed") and len(w) > 4:
        yield w[:-2]
        yield w[:-1]
    if w.endswith("ing") and len(w) > 5:
        yield w[:-3]
        yield w[:-3] + "e"


def _query_arasaac_single(word: str) -> Tuple[str, int | None]:
    for variant in _lemma_variants(word):
        q = urllib.parse.quote(variant)
        url = ARASAAC_SEARCH_URL.format(query=q)
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "TOEIC990-ContentEngine/1.0"})
            with urllib.request.urlopen(req, timeout=5) as resp:
                items = json.loads(resp.read().decode("utf-8"))
            if isinstance(items, list) and items and items[0].get("_id"):
                return word.lower(), int(items[0]["_id"])
        except Exception:
            continue
    return word.lower(), None


def enrich_missing_words(raw_dir: Path, lemmas: Iterable[str], fetch_network: bool = True) -> Tuple[Dict[str, str], int, int]:
    """Map missing lemmas to arasaac: or openmoji: paths, caching results in raw/pictograms_cache.json."""
    cache_file = raw_dir / "pictograms_cache.json"
    cached: Dict[str, str] = {}
    if cache_file.exists():
        try:
            cached = json.loads(cache_file.read_text(encoding="utf-8"))
        except Exception:
            cached = {}

    openmoji_idx: Dict[str, str] = {}
    try:
        openmoji_idx = build_openmoji_index(raw_dir)
    except Exception:
        openmoji_idx = {}

    mapping: Dict[str, str] = {}
    remaining: List[str] = []

    for lemma in lemmas:
        key = lemma.strip().lower()
        if not key:
            continue
        if key in cached:
            if cached[key]:
                mapping[key] = cached[key]
            continue
        # Try OpenMoji first (instant local JSON index)
        om_hit = ""
        for v in _lemma_variants(key):
            if v in openmoji_idx:
                om_hit = f"openmoji:{openmoji_idx[v]}"
                break
        if om_hit:
            mapping[key] = om_hit
            cached[key] = om_hit
        else:
            remaining.append(key)

    if fetch_network and remaining:
        with ThreadPoolExecutor(max_workers=16) as pool:
            futures = [pool.submit(_query_arasaac_single, w) for w in remaining]
            for fut in as_completed(futures):
                w, pid = fut.result()
                if pid:
                    val = f"arasaac:{pid}"
                    mapping[w] = val
                    cached[w] = val
                else:
                    cached[w] = ""

    if fetch_network or not cache_file.exists():
        raw_dir.mkdir(parents=True, exist_ok=True)
        cache_file.write_text(json.dumps(cached, ensure_ascii=False, indent=2), encoding="utf-8")

    arasaac_hits = sum(1 for v in mapping.values() if v.startswith("arasaac:"))
    openmoji_hits = sum(1 for v in mapping.values() if v.startswith("openmoji:"))
    return mapping, arasaac_hits, openmoji_hits


if __name__ == "__main__":
    import sqlite3

    root = Path(__file__).resolve().parents[1]
    db_path = root.parent / "android-app" / "app" / "src" / "main" / "assets" / "seed_content.db"
    conn = sqlite3.connect(str(db_path))
    rows = conn.execute(
        "SELECT id, lemma FROM words WHERE image_path IS NULL OR length(image_path) = 0"
    ).fetchall()
    conn.close()
    print(f"Words currently missing image_path: {len(rows)}")
    mapping, a_hits, o_hits = enrich_missing_words(root / "raw", [r[1] for r in rows], fetch_network=True)
    print(f"ARASAAC matches: {a_hits}, OpenMoji matches: {o_hits}, Total new: {len(mapping)}")
