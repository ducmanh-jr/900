"""Parsers for cloned open-data repositories (TDict SQLite, CMUdict, Google 10k, Kaikki JSONL, Tatoeba TSV)."""

import csv
import json
import sqlite3
from pathlib import Path


def load_cmudict(path: Path, limit: int | None = None) -> dict[str, str]:
    """Load CMUdict ARPABET pronunciations keyed by lowercase word."""
    entries: dict[str, str] = {}
    if not path.exists():
        return entries

    with path.open("r", encoding="latin-1") as fh:
        for line in fh:
            if line.startswith(";;;") or not line.strip():
                continue
            parts = line.strip().split("  ", maxsplit=1)
            if len(parts) != 2:
                continue
            raw_word, arpabet = parts
            word = raw_word.split("(")[0].lower()
            if word not in entries:
                entries[word] = arpabet
                if limit and len(entries) >= limit:
                    break
    return entries


def load_frequency_list(path: Path) -> dict[str, int]:
    """Load word frequency rank (1-based) from google-10000-english."""
    ranks: dict[str, int] = {}
    if not path.exists():
        return ranks
    with path.open("r", encoding="utf-8") as fh:
        for idx, line in enumerate(fh, start=1):
            word = line.strip().lower()
            if word and word not in ranks:
                ranks[word] = idx
    return ranks


def load_visual_flashcards(path: Path) -> dict[str, dict]:
    """Load Oxford 3000 visual flashcards (image_path + vi translation) keyed by lowercase word."""
    if not path.exists():
        return {}
    items = json.loads(path.read_text(encoding="utf-8"))
    by_word: dict[str, dict] = {}
    for entry in items:
        word = (entry.get("word") or "").strip().lower()
        if not word or not word.isascii():
            continue
        vi_trans = ""
        for tr in entry.get("translations", []):
            if tr.get("language") == "vi" and tr.get("translation"):
                vi_trans = tr["translation"].strip()
                break
        if word not in by_word:
            by_word[word] = {
                "lemma": word,
                "pos": (entry.get("type") or "noun").strip().lower(),
                "cefr_level": (entry.get("level") or "A1").strip().upper(),
                "en_meaning": (entry.get("mean") or "").strip(),
                "vi_meaning": vi_trans,
                "image_path": (entry.get("image") or "").strip(),
            }
    return by_word


def load_tdict_sqlite(
    path: Path,
    frequency_map: dict[str, int] | None = None,
    visual_map: dict[str, dict] | None = None,
    limit: int = 5000,
) -> list[dict]:
    """Load real English-Vietnamese vocabulary, IPA, CEFR, and bilingual examples from TDict SQLite, enriched with visual images."""
    if not path.exists():
        return []

    frequency_map = frequency_map or {}
    visual_map = visual_map or {}
    conn = sqlite3.connect(path)
    conn.row_factory = sqlite3.Row
    try:
        rows = conn.execute(
            """
            SELECT w.id, w.word, w.phonetic_uk, w.phonetic_us, w.cefr_level, w.frequency_rank,
                   d.part_of_speech, d.definition_en, d.definition_vi, d.example_en, d.example_vi
            FROM words w
            JOIN definitions d ON d.word_id = w.id
            WHERE d.definition_vi IS NOT NULL AND TRIM(d.definition_vi) != ''
            ORDER BY COALESCE(w.frequency_rank, 99999) ASC, w.id ASC
            """
        ).fetchall()
    finally:
        conn.close()

    by_key: dict[tuple[str, str], dict] = {}
    seen_lemmas: set[str] = set()
    for row in rows:
        lemma = (row["word"] or "").strip().lower()
        pos = (row["part_of_speech"] or "noun").strip().lower()
        if not lemma or not lemma.isascii():
            continue

        key = (lemma, pos)
        seen_lemmas.add(lemma)
        freq = frequency_map.get(lemma) or row["frequency_rank"] or 9999
        cefr = (row["cefr_level"] or "B1").strip().upper()
        if cefr not in {"A1", "A2", "B1", "B2", "C1", "C2"}:
            cefr = "B1"

        vis = visual_map.get(lemma)
        image_path = vis["image_path"] if vis else ""

        if key not in by_key:
            by_key[key] = {
                "lemma": lemma,
                "pos": pos,
                "cefr_level": cefr,
                "frequency_rank": int(freq),
                "ipa_us": (row["phonetic_us"] or "").strip(),
                "ipa_uk": (row["phonetic_uk"] or "").strip(),
                "image_path": image_path,
                "topic_tags": [f"cefr_{cefr.lower()}", pos],
                "source_id": "tdict",
                "vi_meaning": (row["definition_vi"] or "").strip(),
                "en_meaning": (row["definition_en"] or "").strip(),
                "examples": [],
            }

        ex_en = (row["example_en"] or "").strip()
        ex_vi = (row["example_vi"] or "").strip()
        if ex_en and len(by_key[key]["examples"]) < 2:
            by_key[key]["examples"].append(
                {
                    "en": ex_en,
                    "vi": ex_vi,
                    "source_id": "tdict",
                    "ref": f"tdict:word:{row['id']}",
                }
            )

        if len(by_key) >= limit:
            break

    # Also add remaining visual flashcards that weren't in TDict yet (prioritized by frequency)
    for lemma, vis in visual_map.items():
        if len(by_key) >= limit:
            break
        if lemma in seen_lemmas or not vis.get("vi_meaning"):
            continue
        freq = frequency_map.get(lemma, 5000)
        cefr = vis["cefr_level"] if vis["cefr_level"] in {"A1", "A2", "B1", "B2", "C1", "C2"} else "A2"
        by_key[(lemma, vis["pos"])] = {
            "lemma": lemma,
            "pos": vis["pos"],
            "cefr_level": cefr,
            "frequency_rank": int(freq),
            "ipa_us": "",
            "ipa_uk": "",
            "image_path": vis["image_path"],
            "topic_tags": [f"cefr_{cefr.lower()}", vis["pos"], "visual"],
            "source_id": "vocab-flashcard",
            "vi_meaning": vis["vi_meaning"],
            "en_meaning": vis["en_meaning"],
            "examples": [],
        }

    items = list(by_key.values())
    # Prioritize words that have contextual images and high frequency!
    items.sort(key=lambda item: (0 if item.get("image_path") else 1, item["frequency_rank"], item["lemma"]))
    return items[:limit]


def build_cefr_lessons(words: list[dict]) -> list[dict]:
    """Generate structured CEFR micro-lessons (10 words each) from real ingested words."""
    by_level: dict[str, list[dict]] = {"A1": [], "A2": [], "B1": [], "B2": []}
    for w in words:
        lvl = w.get("cefr_level", "B1")
        if lvl in by_level and len(by_level[lvl]) < 50:
            by_level[lvl].append(w)

    lessons: list[dict] = []
    order = 1
    for level in ("A1", "A2", "B1", "B2"):
        bucket = by_level[level]
        for chunk_idx in range(0, len(bucket), 10):
            chunk = bucket[chunk_idx : chunk_idx + 10]
            if not chunk:
                continue
            sample_words = ", ".join(w["lemma"] for w in chunk[:3])
            lesson_id = f"lesson_{level.lower()}_{chunk_idx // 10 + 1:02d}"
            exercises = []
            for ex_idx, w in enumerate(chunk[:3], start=1):
                distractors = [other["vi_meaning"] for other in chunk if other["lemma"] != w["lemma"]][:2]
                options = [w["vi_meaning"], *distractors]
                exercises.append(
                    {
                        "id": f"{lesson_id}_ex_{ex_idx:02d}",
                        "type": "multiple_choice",
                        "prompt": {
                            "question": f"Nghĩa của từ '{w['lemma']}' ({w['ipa_us'] or w['ipa_uk']}) là gì?",
                            "audio_text": w["lemma"],
                        },
                        "answer": {"options": options, "correct_index": 0},
                    }
                )
            lessons.append(
                {
                    "id": lesson_id,
                    "topic_id": f"cefr_{level.lower()}",
                    "title": f"[{level}] Từ vựng cốt lõi #{chunk_idx // 10 + 1}: {sample_words}...",
                    "level": level,
                    "order_index": order,
                    "estimated_minutes": 5,
                    "exercises": exercises,
                }
            )
            order += 1
    return lessons


def load_kaikki_jsonl(path: Path, limit: int = 3000) -> list[dict]:
    """Stream Kaikki/wiktextract JSONL English entries up to `limit`."""
    items: list[dict] = []
    if not path.exists():
        return items

    with path.open("r", encoding="utf-8") as fh:
        for line in fh:
            if not line.strip():
                continue
            obj = json.loads(line)
            if obj.get("lang_code") != "en":
                continue
            word = obj.get("word", "").strip()
            if not word or " " in word:
                continue
            items.append(obj)
            if len(items) >= limit:
                break
    return items


def load_tatoeba_tsv(path: Path, lang: str = "eng", limit: int = 5000) -> list[tuple[str, str]]:
    """Load Tatoeba sentences.csv (id, lang, text) filtered by language."""
    rows: list[tuple[str, str]] = []
    if not path.exists():
        return rows

    with path.open("r", encoding="utf-8", newline="") as fh:
        reader = csv.reader(fh, delimiter="\t")
        for row in reader:
            if len(row) >= 3 and row[1] == lang:
                rows.append((row[0], row[2]))
                if len(rows) >= limit:
                    break
    return rows
