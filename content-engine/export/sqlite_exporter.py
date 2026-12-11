"""Export normalized content, TOEIC Part 1-7 banks, paraphrases, grammar guides, and license provenance into seed_content.db + manifest.json."""

import hashlib
import json
import sqlite3
from datetime import datetime, timezone
from pathlib import Path

from normalization.normalizer import NormalizedWord
from sources.registry import LICENSES, SOURCES

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;

CREATE TABLE licenses (
    id TEXT PRIMARY KEY,
    identifier TEXT NOT NULL,
    name TEXT NOT NULL,
    commercial_allowed INTEGER NOT NULL,
    attribution_required INTEGER NOT NULL,
    share_alike INTEGER NOT NULL,
    source_url TEXT NOT NULL,
    notes TEXT NOT NULL
);

CREATE TABLE content_sources (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    source_url TEXT NOT NULL,
    version TEXT NOT NULL,
    license_id TEXT NOT NULL REFERENCES licenses(id),
    attribution_text TEXT NOT NULL,
    imported_at TEXT NOT NULL,
    checksum TEXT NOT NULL
);

CREATE TABLE words (
    id TEXT PRIMARY KEY,
    lemma TEXT NOT NULL,
    pos TEXT NOT NULL,
    cefr_level TEXT NOT NULL,
    frequency_rank INTEGER NOT NULL,
    ipa_us TEXT NOT NULL,
    ipa_uk TEXT NOT NULL,
    image_path TEXT NOT NULL DEFAULT '',
    topic_tags TEXT NOT NULL
);

CREATE TABLE definitions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    word_id TEXT NOT NULL REFERENCES words(id) ON DELETE CASCADE,
    lang TEXT NOT NULL,
    meaning TEXT NOT NULL,
    order_index INTEGER NOT NULL
);

CREATE TABLE examples (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    word_id TEXT NOT NULL REFERENCES words(id) ON DELETE CASCADE,
    en_text TEXT NOT NULL,
    vi_text TEXT NOT NULL,
    audio_asset_id TEXT,
    difficulty TEXT NOT NULL
);

CREATE TABLE lessons (
    id TEXT PRIMARY KEY,
    topic_id TEXT NOT NULL,
    title TEXT NOT NULL,
    level TEXT NOT NULL,
    order_index INTEGER NOT NULL,
    estimated_minutes INTEGER NOT NULL
);

CREATE TABLE exercises (
    id TEXT PRIMARY KEY,
    lesson_id TEXT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
    type TEXT NOT NULL,
    prompt_json TEXT NOT NULL,
    answer_json TEXT NOT NULL
);

CREATE TABLE toeic_questions (
    id TEXT PRIMARY KEY,
    part TEXT NOT NULL,
    difficulty TEXT NOT NULL,
    group_id TEXT NOT NULL,
    skill_tag TEXT NOT NULL,
    literacy_skill TEXT NOT NULL,
    prompt TEXT NOT NULL,
    passage TEXT NOT NULL,
    audio_text TEXT NOT NULL,
    image_asset TEXT NOT NULL,
    options_json TEXT NOT NULL,
    correct_index INTEGER NOT NULL,
    evidence TEXT NOT NULL,
    evidence_location TEXT NOT NULL,
    explanation_vi TEXT NOT NULL,
    tactic_hint TEXT NOT NULL,
    tags_json TEXT NOT NULL,
    source_id TEXT NOT NULL REFERENCES content_sources(id)
);

CREATE TABLE paraphrases (
    id TEXT PRIMARY KEY,
    term_a TEXT NOT NULL,
    term_b TEXT NOT NULL,
    vi_meaning TEXT NOT NULL,
    part_focus TEXT NOT NULL,
    example_a TEXT NOT NULL,
    example_b TEXT NOT NULL
);

CREATE TABLE grammar_guides (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    level TEXT NOT NULL,
    parts TEXT NOT NULL,
    summary TEXT NOT NULL,
    formula TEXT NOT NULL,
    example_en TEXT NOT NULL,
    example_vi TEXT NOT NULL,
    pitfall TEXT NOT NULL,
    tags TEXT NOT NULL
);

CREATE TABLE word_forms (
    form TEXT PRIMARY KEY,
    lemma TEXT NOT NULL,
    form_type TEXT NOT NULL
);

CREATE TABLE collocations (
    id TEXT PRIMARY KEY,
    phrase TEXT NOT NULL,
    vi_meaning TEXT NOT NULL,
    category TEXT NOT NULL,
    pattern TEXT NOT NULL,
    parts TEXT NOT NULL,
    example_en TEXT NOT NULL
);

CREATE TABLE tactical_cards (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,
    title TEXT NOT NULL,
    rule_vi TEXT NOT NULL,
    example_en TEXT NOT NULL
);

CREATE TABLE sentence_pairs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    en_text TEXT NOT NULL,
    vi_text TEXT NOT NULL,
    word_count INTEGER NOT NULL,
    difficulty TEXT NOT NULL,
    source_id TEXT NOT NULL REFERENCES content_sources(id)
);

CREATE TABLE content_provenance (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    content_type TEXT NOT NULL,
    content_id TEXT NOT NULL,
    source_id TEXT NOT NULL REFERENCES content_sources(id),
    original_reference TEXT NOT NULL,
    license_id TEXT NOT NULL REFERENCES licenses(id),
    author TEXT NOT NULL,
    modification_notes TEXT NOT NULL
);

CREATE INDEX idx_words_lemma ON words(lemma);
CREATE INDEX idx_words_cefr ON words(cefr_level);
CREATE INDEX idx_definitions_word ON definitions(word_id);
CREATE INDEX idx_examples_word ON examples(word_id);
CREATE INDEX idx_exercises_lesson ON exercises(lesson_id);
CREATE INDEX idx_toeic_part_diff ON toeic_questions(part, difficulty);
CREATE INDEX idx_toeic_group ON toeic_questions(group_id);
CREATE INDEX idx_sentence_pairs_diff ON sentence_pairs(difficulty);

CREATE VIRTUAL TABLE words_fts USING fts5(
    word_id UNINDEXED,
    lemma,
    topic_tags
);
"""


def _sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def export_sqlite_bundle(
    words: list[NormalizedWord],
    lessons: list[dict],
    output_dir: Path,
    release_version: str = "2.1.0-toeic990",
    toeic_questions: list[dict] | None = None,
    paraphrases: list[dict] | None = None,
    grammar_guides: list[dict] | None = None,
    word_forms: list[tuple[str, str, str]] | None = None,
    collocations: list[dict] | None = None,
    tactical_cards: list[dict] | None = None,
    sentence_pairs: list | None = None,
) -> dict:
    """Write seed_content.db and manifest.json into `output_dir`."""
    toeic_questions = toeic_questions or []
    paraphrases = paraphrases or []
    grammar_guides = grammar_guides or []
    word_forms = word_forms or []
    collocations = collocations or []
    tactical_cards = tactical_cards or []
    sentence_pairs = sentence_pairs or []

    output_dir.mkdir(parents=True, exist_ok=True)
    db_path = output_dir / "seed_content.db"
    if db_path.exists():
        db_path.unlink()

    now_iso = datetime.now(timezone.utc).isoformat()
    conn = sqlite3.connect(db_path)
    try:
        conn.executescript(SCHEMA_SQL)

        for lic in LICENSES.values():
            conn.execute(
                """
                INSERT INTO licenses (id, identifier, name, commercial_allowed, attribution_required, share_alike, source_url, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    lic.id,
                    lic.identifier,
                    lic.name,
                    int(lic.commercial_allowed),
                    int(lic.attribution_required),
                    int(lic.share_alike),
                    lic.source_url,
                    lic.notes,
                ),
            )

        for src in SOURCES.values():
            conn.execute(
                """
                INSERT INTO content_sources (id, name, source_url, version, license_id, attribution_text, imported_at, checksum)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    src.id,
                    src.name,
                    src.source_url,
                    src.version,
                    src.license_id,
                    src.attribution_text,
                    now_iso,
                    "toeic990-bundle",
                ),
            )

        for w in words:
            tags_json = json.dumps(w.topic_tags, ensure_ascii=False)
            conn.execute(
                """
                INSERT INTO words (id, lemma, pos, cefr_level, frequency_rank, ipa_us, ipa_uk, image_path, topic_tags)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (w.id, w.lemma, w.pos, w.cefr_level, w.frequency_rank, w.ipa_us, w.ipa_uk, w.image_path, tags_json),
            )
            conn.execute(
                "INSERT INTO words_fts (word_id, lemma, topic_tags) VALUES (?, ?, ?)",
                (w.id, w.lemma, " ".join(w.topic_tags)),
            )
            for d in w.definitions:
                conn.execute(
                    "INSERT INTO definitions (word_id, lang, meaning, order_index) VALUES (?, ?, ?, ?)",
                    (w.id, d["lang"], d["meaning"], d["order_index"]),
                )
            for ex in w.examples:
                conn.execute(
                    """
                    INSERT INTO examples (word_id, en_text, vi_text, audio_asset_id, difficulty)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    (w.id, ex["en_text"], ex["vi_text"], ex["audio_asset_id"], ex["difficulty"]),
                )
            for prov in w.provenance:
                conn.execute(
                    """
                    INSERT INTO content_provenance (
                        content_type, content_id, source_id, original_reference, license_id, author, modification_notes
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        prov["content_type"],
                        prov["content_id"],
                        prov["source_id"],
                        prov["original_reference"],
                        prov["license_id"],
                        prov["author"],
                        prov["modification_notes"],
                    ),
                )

        exercise_count = 0
        for lesson in lessons:
            conn.execute(
                """
                INSERT INTO lessons (id, topic_id, title, level, order_index, estimated_minutes)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                (
                    lesson["id"],
                    lesson["topic_id"],
                    lesson["title"],
                    lesson["level"],
                    lesson["order_index"],
                    lesson["estimated_minutes"],
                ),
            )
            for ex in lesson.get("exercises", []):
                exercise_count += 1
                conn.execute(
                    """
                    INSERT INTO exercises (id, lesson_id, type, prompt_json, answer_json)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    (
                        ex["id"],
                        lesson["id"],
                        ex["type"],
                        json.dumps(ex["prompt"], ensure_ascii=False),
                        json.dumps(ex["answer"], ensure_ascii=False),
                    ),
                )

        for q in toeic_questions:
            conn.execute(
                """
                INSERT INTO toeic_questions (
                    id, part, difficulty, group_id, skill_tag, literacy_skill, prompt, passage,
                    audio_text, image_asset, options_json, correct_index, evidence, evidence_location,
                    explanation_vi, tactic_hint, tags_json, source_id
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    q["id"],
                    q["part"],
                    q["difficulty"],
                    q["group_id"],
                    q["skill_tag"],
                    q["literacy_skill"],
                    q["prompt"],
                    q["passage"],
                    q["audio_text"],
                    q["image_asset"],
                    json.dumps(q["options"], ensure_ascii=False),
                    int(q["correct_index"]),
                    q["evidence"],
                    q["evidence_location"],
                    q["explanation_vi"],
                    q["tactic_hint"],
                    json.dumps(q["tags"], ensure_ascii=False),
                    q.get("source_id", "toeic-question-ocean"),
                ),
            )

        for p in paraphrases:
            conn.execute(
                """
                INSERT INTO paraphrases (id, term_a, term_b, vi_meaning, part_focus, example_a, example_b)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    p["id"],
                    p["term_a"],
                    p["term_b"],
                    p["vi_meaning"],
                    p["part_focus"],
                    p["example_a"],
                    p["example_b"],
                ),
            )

        for g in grammar_guides:
            conn.execute(
                """
                INSERT INTO grammar_guides (id, title, level, parts, summary, formula, example_en, example_vi, pitfall, tags)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    g["id"],
                    g["title"],
                    g["level"],
                    g["parts"],
                    g["summary"],
                    g["formula"],
                    g["example_en"],
                    g["example_vi"],
                    g["pitfall"],
                    g["tags"],
                ),
            )

        if word_forms:
            conn.executemany(
                "INSERT OR IGNORE INTO word_forms (form, lemma, form_type) VALUES (?, ?, ?)",
                word_forms,
            )

        for col in collocations:
            conn.execute(
                """
                INSERT INTO collocations (id, phrase, vi_meaning, category, pattern, parts, example_en)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    col["id"],
                    col["phrase"],
                    col["vi_meaning"],
                    col["category"],
                    col["pattern"],
                    col["parts"],
                    col["example_en"],
                ),
            )

        for card in tactical_cards:
            conn.execute(
                """
                INSERT INTO tactical_cards (id, category, title, rule_vi, example_en)
                VALUES (?, ?, ?, ?, ?)
                """,
                (
                    card["id"],
                    card["category"],
                    card["title"],
                    card["rule_vi"],
                    card["example_en"],
                ),
            )

        for sp in sentence_pairs:
            conn.execute(
                """
                INSERT INTO sentence_pairs (en_text, vi_text, word_count, difficulty, source_id)
                VALUES (?, ?, ?, ?, ?)
                """,
                (
                    sp.en_text,
                    sp.vi_text,
                    sp.word_count,
                    sp.difficulty,
                    sp.source_id,
                ),
            )

        conn.commit()
    finally:
        conn.close()

    manifest = {
        "release_version": release_version,
        "generated_at": now_iso,
        "db_file": "seed_content.db",
        "sha256": _sha256_file(db_path),
        "size_bytes": db_path.stat().st_size,
        "counts": {
            "words": len(words),
            "lessons": len(lessons),
            "exercises": exercise_count,
            "toeic_questions": len(toeic_questions),
            "paraphrases": len(paraphrases),
            "grammar_guides": len(grammar_guides),
            "word_forms": len(word_forms),
            "collocations": len(collocations),
            "tactical_cards": len(tactical_cards),
            "sentence_pairs": len(sentence_pairs),
            "sources": len(SOURCES),
            "licenses": len(LICENSES),
        },
    }
    manifest_path = output_dir / "manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")
    return manifest
