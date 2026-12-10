"""Normalize raw lexical entries, resolve IPA from CMUdict ARPABET, and audit licenses."""

from dataclasses import dataclass, field

from license_audit.auditor import validate_record_license
from normalization.arpabet_to_ipa import arpabet_to_ipa


@dataclass
class NormalizedWord:
    id: str
    lemma: str
    pos: str
    cefr_level: str
    frequency_rank: int
    ipa_us: str
    ipa_uk: str
    image_path: str
    topic_tags: list[str]
    definitions: list[dict] = field(default_factory=list)
    examples: list[dict] = field(default_factory=list)
    provenance: list[dict] = field(default_factory=list)


def normalize_words(
    raw_words: list[dict],
    cmudict_map: dict[str, str] | None = None,
) -> list[NormalizedWord]:
    """Deduplicate, normalize IPA, and attach license provenance to each word."""
    cmudict_map = cmudict_map or {}
    seen_keys: set[tuple[str, str]] = set()
    normalized: list[NormalizedWord] = []

    for idx, item in enumerate(raw_words, start=1):
        lemma = item["lemma"].strip().lower()
        pos = item.get("pos", "noun").strip().lower()
        dedup_key = (lemma, pos)
        if dedup_key in seen_keys:
            continue
        seen_keys.add(dedup_key)

        source_id = item.get("source_id", "kaikki")
        license_id = validate_record_license(source_id)

        ipa_us = item.get("ipa_us", "").strip()
        ipa_uk = item.get("ipa_uk", "").strip()
        arpabet = item.get("arpabet") or cmudict_map.get(lemma, "")

        provenance_entries = [
            {
                "content_type": "word",
                "content_id": f"w_{idx:05d}",
                "source_id": source_id,
                "original_reference": f"{source_id}:{lemma}",
                "license_id": license_id,
                "author": source_id,
                "modification_notes": "Normalized lemma and metadata.",
            }
        ]

        if not ipa_us and arpabet:
            ipa_us = arpabet_to_ipa(arpabet)
            cmu_license = validate_record_license("cmudict")
            provenance_entries.append(
                {
                    "content_type": "pronunciation",
                    "content_id": f"w_{idx:05d}",
                    "source_id": "cmudict",
                    "original_reference": f"cmudict:{lemma.upper()}",
                    "license_id": cmu_license,
                    "author": "CMU",
                    "modification_notes": "Converted ARPABET to IPA.",
                }
            )

        word_id = f"w_{idx:05d}"
        definitions = []
        if item.get("vi_meaning"):
            curated_license = validate_record_license("curated")
            definitions.append({"lang": "vi", "meaning": item["vi_meaning"], "order_index": 0})
            provenance_entries.append(
                {
                    "content_type": "definition_vi",
                    "content_id": word_id,
                    "source_id": "curated",
                    "original_reference": f"curated:{lemma}",
                    "license_id": curated_license,
                    "author": "App Curated",
                    "modification_notes": "Vietnamese translation.",
                }
            )
        if item.get("en_meaning"):
            definitions.append({"lang": "en", "meaning": item["en_meaning"], "order_index": 1})

        examples = []
        for ex in item.get("examples", []):
            ex_source = ex.get("source_id", "tatoeba")
            ex_license = validate_record_license(ex_source)
            examples.append(
                {
                    "en_text": ex["en"],
                    "vi_text": ex.get("vi", ""),
                    "audio_asset_id": ex.get("audio_asset_id"),
                    "difficulty": item.get("cefr_level", "A1"),
                }
            )
            provenance_entries.append(
                {
                    "content_type": "example",
                    "content_id": word_id,
                    "source_id": ex_source,
                    "original_reference": ex.get("ref", f"{ex_source}:{lemma}"),
                    "license_id": ex_license,
                    "author": ex_source,
                    "modification_notes": "Paired with Vietnamese translation.",
                }
            )

        normalized.append(
            NormalizedWord(
                id=word_id,
                lemma=lemma,
                pos=pos,
                cefr_level=item.get("cefr_level", "A1"),
                frequency_rank=int(item.get("frequency_rank", 9999)),
                ipa_us=ipa_us,
                ipa_uk=ipa_uk or ipa_us,
                image_path=item.get("image_path", "").strip(),
                topic_tags=item.get("topic_tags", []),
                definitions=definitions,
                examples=examples,
                provenance=provenance_entries,
            )
        )

    return normalized
