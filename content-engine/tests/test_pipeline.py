"""Tests for ARPABET-to-IPA conversion, license auditing, TOEIC localization, and SQLite export."""

import json
import sqlite3
import tempfile
import unittest
from pathlib import Path

from export.sqlite_exporter import export_sqlite_bundle
from ingestion.starter_dataset import STARTER_LESSONS, STARTER_WORDS
from ingestion.toeic_curriculum import CURATED_EXTRA_TOEIC_QUESTIONS, build_toeic_lessons
from ingestion.toeic_extras import TOEIC_COLLOCATIONS, TOEIC_TACTICAL_CARDS
from ingestion.toeic_importer import (
    TOEIC_GRAMMAR_GUIDES,
    TOEIC_PARAPHRASES,
    _assign_toeic_topics,
    _sanitize_cjk_vi,
    load_toeic_questions,
)
from license_audit.auditor import LicenseAuditError, validate_record_license
from normalization.arpabet_to_ipa import arpabet_to_ipa
from normalization.normalizer import normalize_words


class ContentEngineTests(unittest.TestCase):
    def test_arpabet_to_ipa_converts_stress_and_schwa(self) -> None:
        ipa = arpabet_to_ipa("N IH0 G OW1 SH IY0 EY2 T")
        self.assertEqual(ipa, "/nɪɡˈoʊʃiˌeɪt/")

    def test_license_audit_blocks_unknown_or_noncommercial(self) -> None:
        with self.assertRaises(LicenseAuditError):
            validate_record_license("unknown_source")
        with self.assertRaises(LicenseAuditError):
            validate_record_license("kaikki", license_id="cc-by-nc-4.0")

    def test_toeic_question_importer_localizes_and_validates_evidence(self) -> None:
        sample = [
            {
                "id": "P7-TEST-1",
                "part": "7",
                "difficulty": "800",
                "category": "單篇閱讀",
                "prompt": "Why is the lobby closed?",
                "choices": ["Floor repairs", "Staff holiday", "Private event", "Power outage"],
                "answer": 0,
                "passage": "The main lobby is closed this week for floor repairs.",
                "evidence": "closed this week for floor repairs",
                "evidenceLocation": "第 1 句",
                "literacySkill": "目的意圖",
                "tags": ["part7"],
            }
        ]
        with tempfile.TemporaryDirectory() as tmp:
            json_path = Path(tmp) / "q.json"
            json_path.write_text(json.dumps(sample), encoding="utf-8")
            items = load_toeic_questions(json_path)
            self.assertEqual(len(items), 1 + len(CURATED_EXTRA_TOEIC_QUESTIONS))
            q = next(x for x in items if x["id"] == "P7-TEST-1")
            self.assertEqual(q["skill_tag"], "Đọc hiểu 1 đoạn (Part 7)")
            self.assertEqual(q["literacy_skill"], "Mục đích & Ý định")
            self.assertIn("Floor repairs", q["explanation_vi"])
            self.assertFalse(any("\u4e00" <= ch <= "\u9fff" for ch in q["explanation_vi"]))

    def test_full_pipeline_exports_valid_sqlite_fts5_and_toeic_tables(self) -> None:
        words = normalize_words(STARTER_WORDS)
        negotiate = next(w for w in words if w.lemma == "negotiate")
        self.assertEqual(negotiate.ipa_us, "/nɪɡˈoʊʃiˌeɪt/")

        sample_questions = [
            {
                "id": "P5-TEST-1",
                "part": "5",
                "difficulty": "600",
                "group_id": "P5-TEST-1",
                "skill_tag": "Đảo ngữ (Inversion)",
                "literacy_skill": "",
                "prompt": "Had the report _____ earlier, the meeting would have ended on time.",
                "passage": "",
                "audio_text": "",
                "image_asset": "",
                "options": ["been submitted", "submitted", "submitting", "submit"],
                "correct_index": 0,
                "evidence": "",
                "evidence_location": "",
                "explanation_vi": "Đáp án đúng: been submitted.",
                "tactic_hint": "Part 5",
                "tags": ["inversion"],
                "source_id": "toeic-question-ocean",
            }
        ]

        with tempfile.TemporaryDirectory() as tmp:
            out_dir = Path(tmp)
            manifest = export_sqlite_bundle(
                words,
                STARTER_LESSONS,
                out_dir,
                toeic_questions=sample_questions,
                paraphrases=TOEIC_PARAPHRASES,
                grammar_guides=TOEIC_GRAMMAR_GUIDES,
                word_forms=[("negotiated", "negotiate", "past")],
                collocations=TOEIC_COLLOCATIONS,
                tactical_cards=TOEIC_TACTICAL_CARDS,
            )
            self.assertEqual(manifest["counts"]["words"], len(STARTER_WORDS))
            self.assertEqual(manifest["counts"]["toeic_questions"], 1)
            self.assertEqual(manifest["counts"]["paraphrases"], len(TOEIC_PARAPHRASES))
            self.assertEqual(manifest["counts"]["grammar_guides"], len(TOEIC_GRAMMAR_GUIDES))
            self.assertEqual(manifest["counts"]["word_forms"], 1)
            self.assertEqual(manifest["counts"]["collocations"], len(TOEIC_COLLOCATIONS))
            self.assertEqual(manifest["counts"]["tactical_cards"], len(TOEIC_TACTICAL_CARDS))

            db_path = out_dir / "seed_content.db"
            conn = sqlite3.connect(db_path)
            try:
                fts_hits = conn.execute(
                    "SELECT word_id, lemma FROM words_fts WHERE words_fts MATCH 'negotiate'"
                ).fetchall()
                self.assertEqual(len(fts_hits), 1)
                q_count = conn.execute("SELECT COUNT(*) FROM toeic_questions").fetchone()[0]
                self.assertEqual(q_count, 1)
                prov_count = conn.execute("SELECT COUNT(*) FROM content_provenance").fetchone()[0]
                self.assertGreater(prov_count, 0)
            finally:
                conn.close()

    def test_topic_regex_cjk_sanitizer_and_curriculum_depth(self) -> None:
        tags = _assign_toeic_topics("friendship", "mutual friendship and syntax", "", [])
        self.assertNotIn("toeic_logistics", tags)
        self.assertNotIn("toeic_finance", tags)

        cleaned = _sanitize_cjk_vi("Cảnh sát bắt tên tù nhân vượt狱.")
        self.assertEqual(cleaned, "Cảnh sát bắt tên tù nhân vượt ngục.")
        self.assertFalse(any("\u4e00" <= ch <= "\u9fff" for ch in cleaned))

        self.assertEqual(len(TOEIC_GRAMMAR_GUIDES), 18)
        self.assertEqual(len(TOEIC_PARAPHRASES), 48)
        self.assertEqual(len(TOEIC_COLLOCATIONS), 72)
        self.assertEqual(len(TOEIC_TACTICAL_CARDS), 48)
        self.assertGreaterEqual(len(CURATED_EXTRA_TOEIC_QUESTIONS), 16)

        lessons = build_toeic_lessons(normalize_words(STARTER_WORDS), TOEIC_PARAPHRASES, TOEIC_COLLOCATIONS)
        self.assertEqual(len(lessons), 14)
        self.assertTrue(all(len(ls["exercises"]) == 6 for ls in lessons))



if __name__ == "__main__":
    unittest.main()
