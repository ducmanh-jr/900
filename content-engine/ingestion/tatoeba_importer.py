"""Load and filter Tatoeba English-Vietnamese sentence pairs (CC-BY 2.0 FR)."""

from dataclasses import dataclass
from pathlib import Path
import re


@dataclass(frozen=True)
class SentencePair:
    en_text: str
    vi_text: str
    word_count: int
    difficulty: str
    source_id: str = "tatoeba"


_VALID_EN_RE = re.compile(r"^[A-Za-z0-9\s.,!?'\"\-:;()]+$")


def load_tatoeba_pairs(
    en_path: Path,
    vi_path: Path,
    max_pairs: int = 6000,
) -> list[SentencePair]:
    """Load clean, deduplicated English-Vietnamese sentence pairs from OPUS Tatoeba files."""
    if not en_path.exists() or not vi_path.exists():
        return []

    en_lines = en_path.read_text(encoding="utf-8", errors="ignore").splitlines()
    vi_lines = vi_path.read_text(encoding="utf-8", errors="ignore").splitlines()

    seen_en: set[str] = set()
    results: list[SentencePair] = []

    for en_raw, vi_raw in zip(en_lines, vi_lines):
        en = " ".join(en_raw.strip().split())
        vi = " ".join(vi_raw.strip().split())
        if not en or not vi:
            continue
        if len(en) < 12 or len(en) > 140 or len(vi) < 6:
            continue
        if not _VALID_EN_RE.match(en):
            continue

        words = en.split()
        wc = len(words)
        if wc < 4 or wc > 20:
            continue

        key = en.lower()
        if key in seen_en:
            continue
        seen_en.add(key)

        if wc <= 7:
            diff = "400"
        elif wc <= 12:
            diff = "600"
        else:
            diff = "800"

        results.append(
            SentencePair(
                en_text=en,
                vi_text=vi,
                word_count=wc,
                difficulty=diff,
            )
        )
        if len(results) >= max_pairs:
            break

    return results
