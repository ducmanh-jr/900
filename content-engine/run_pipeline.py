"""CLI entrypoint for the TOEIC 990 Content Engine."""

import argparse
from concurrent.futures import ThreadPoolExecutor, as_completed
import json
import shutil
import urllib.request
from pathlib import Path

from export.sqlite_exporter import export_sqlite_bundle
from ingestion.dump_loader import (
    build_cefr_lessons,
    load_cmudict,
    load_frequency_list,
    load_tdict_sqlite,
    load_visual_flashcards,
)
from ingestion.starter_dataset import STARTER_LESSONS, STARTER_WORDS
from ingestion.pictograms_importer import enrich_missing_words
from ingestion.tatoeba_importer import load_tatoeba_pairs
from ingestion.toeic_curriculum import build_toeic_lessons
from ingestion.toeic_extras import (
    TOEIC_COLLOCATIONS,
    TOEIC_TACTICAL_CARDS,
    load_openjam_word_forms,
)
from ingestion.toeic_importer import (
    TOEIC_GRAMMAR_GUIDES,
    TOEIC_PARAPHRASES,
    load_existing_seed_words,
    load_toeic_questions,
)
from normalization.normalizer import normalize_words


def download_top_images(words: list, dest_dir: Path, count: int = 40) -> int:
    """Download top `count` contextual WebP images into `dest_dir` in parallel for offline Android bundling."""
    dest_dir.mkdir(parents=True, exist_ok=True)
    candidates: list[tuple[str, Path]] = []
    seen_files: set[str] = set()
    for w in words:
        if len(candidates) >= count:
            break
        if not w.image_path:
            continue
        filename = Path(w.image_path).name
        if filename in seen_files:
            continue
        seen_files.add(filename)
        target = dest_dir / filename
        candidates.append((w.image_path, target))

    def _fetch(item: tuple[str, Path]) -> bool:
        img_path, target = item
        if target.exists() and target.stat().st_size > 500:
            return True
        url = f"https://raw.githubusercontent.com/dnizfor/vocabulary-flashcard-dataset/main/{img_path}"
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
            data = urllib.request.urlopen(req, timeout=12).read()
            if len(data) > 500:
                target.write_bytes(data)
                return True
        except Exception:
            return False
        return False

    downloaded = 0
    with ThreadPoolExecutor(max_workers=16) as pool:
        futures = [pool.submit(_fetch, c) for c in candidates]
        for fut in as_completed(futures):
            if fut.result():
                downloaded += 1
    return downloaded


def main() -> None:
    parser = argparse.ArgumentParser(description="Build seed_content.db for the TOEIC 990 Android App.")
    parser.add_argument(
        "--tdict",
        type=Path,
        default=Path("raw/TDict/data/dictionary_en_vi.sqlite"),
        help="Path to cloned TDict English-Vietnamese SQLite database.",
    )
    parser.add_argument(
        "--existing-words-db",
        type=Path,
        default=Path("raw/existing_seed_words.db"),
        help="Fallback pre-built seed SQLite containing 5,000 English-Vietnamese words.",
    )
    parser.add_argument(
        "--toeic-json",
        type=Path,
        default=Path("raw/toeic_question_ocean.json"),
        help="Path to extracted MIT-licensed TOEIC question bank JSON.",
    )
    parser.add_argument(
        "--part1-assets",
        type=Path,
        default=Path("../android-app/app/src/main/assets/part1"),
        help="Directory containing Part 1 offline JPG assets.",
    )
    parser.add_argument(
        "--visual",
        type=Path,
        default=Path("raw/vocabulary-flashcard-dataset/data/data.json"),
        help="Path to Oxford 3000 visual flashcard JSON.",
    )
    parser.add_argument(
        "--cmudict",
        type=Path,
        default=Path("raw/cmudict/cmudict.dict"),
        help="Path to cloned CMUdict file to enrich missing US IPA.",
    )
    parser.add_argument(
        "--freq",
        type=Path,
        default=Path("raw/google-10000-english/google-10000-english-usa-no-swears.txt"),
        help="Path to Google 10,000 English frequency list.",
    )
    parser.add_argument("--limit", type=int, default=5000, help="Maximum words to export.")
    parser.add_argument(
        "--output",
        type=Path,
        default=Path("data"),
        help="Output directory for seed_content.db and manifest.json.",
    )
    parser.add_argument("--download-images", type=int, default=0, help="Count of offline WebP images to bundle.")
    parser.add_argument(
        "--openjam-words",
        type=Path,
        default=Path("../references/openjam/data/json/words_en.json"),
        help="Path to Openjam words_en.json for lemma mapping.",
    )
    parser.add_argument(
        "--openjam-forms",
        type=Path,
        default=Path("../references/openjam/data/json/word_forms.json"),
        help="Path to Openjam word_forms.json for irregular/inflected word forms.",
    )
    parser.add_argument("--version", default="2.1.0-toeic990", help="Content release version.")
    parser.add_argument("--sync-android", action="store_true", default=True, help="Copy seed_content.db to Android assets.")
    args = parser.parse_args()

    cmudict_map = load_cmudict(args.cmudict)
    freq_map = load_frequency_list(args.freq)
    visual_map = load_visual_flashcards(args.visual)

    if args.tdict.exists():
        raw_words = load_tdict_sqlite(args.tdict, frequency_map=freq_map, visual_map=visual_map, limit=args.limit)
    elif args.existing_words_db.exists():
        raw_words = load_existing_seed_words(args.existing_words_db)[: args.limit]
    else:
        raw_words = STARTER_WORDS

    normalized_words = normalize_words(raw_words, cmudict_map=cmudict_map)

    # Enrich missing image_path using Word Atlas (CC BY 4.0)
    wa_path = Path("raw/word-atlas.json")
    if wa_path.exists():
        wa_data = json.loads(wa_path.read_text(encoding="utf-8"))
        wa_by_word = {
            item["w"].strip().lower(): item["id"].strip()
            for item in wa_data
            if item.get("w") and item.get("id")
        }
        enriched_wa = 0
        for nw in normalized_words:
            if not nw.image_path:
                wid = wa_by_word.get(nw.lemma.lower())
                if wid:
                    nw.image_path = f"atlas:{wid}.webp"
                    enriched_wa += 1
        print(f"Enriched {enriched_wa} additional words with Word Atlas WebP illustrations.")

    # Enrich remaining missing image_path using OpenMoji (CC BY-SA 4.0) & ARASAAC (CC BY-NC-SA 4.0)
    missing_lemmas = [nw.lemma for nw in normalized_words if not nw.image_path]
    if missing_lemmas and (Path("raw/pictograms_cache.json").exists() or Path("raw/openmoji.json").exists()):
        pic_map, a_hits, o_hits = enrich_missing_words(
            Path("raw"),
            missing_lemmas,
            fetch_network=not Path("raw/pictograms_cache.json").exists(),
        )
        enriched_pic = 0
        for nw in normalized_words:
            if not nw.image_path:
                hit = pic_map.get(nw.lemma.lower())
                if hit:
                    nw.image_path = hit
                    enriched_pic += 1
        print(f"Enriched {enriched_pic} additional words with OpenMoji ({o_hits}) & ARASAAC ({a_hits}) pictograms.")

    if args.tdict.exists() or args.existing_words_db.exists():
        lessons = build_toeic_lessons(normalized_words, TOEIC_PARAPHRASES, TOEIC_COLLOCATIONS)
    else:
        lessons = STARTER_LESSONS
    if args.download_images > 0:
        bundled = download_top_images(
            normalized_words,
            Path("../android-app/app/src/main/assets/vocab_images"),
            count=args.download_images,
        )
        print(f"Bundled {bundled} offline WebP images into Android assets.")

    toeic_questions = load_toeic_questions(args.toeic_json, part1_assets_dir=args.part1_assets)
    word_forms = load_openjam_word_forms(args.openjam_words, args.openjam_forms)
    sentence_pairs = load_tatoeba_pairs(
        Path("raw/tatoeba_en_vi/Tatoeba.en-vi.en"),
        Path("raw/tatoeba_en_vi/Tatoeba.en-vi.vi"),
        max_pairs=6000,
    )

    manifest = export_sqlite_bundle(
        words=normalized_words,
        lessons=lessons,
        output_dir=args.output,
        release_version=args.version,
        toeic_questions=toeic_questions,
        paraphrases=TOEIC_PARAPHRASES,
        grammar_guides=TOEIC_GRAMMAR_GUIDES,
        word_forms=word_forms,
        collocations=TOEIC_COLLOCATIONS,
        tactical_cards=TOEIC_TACTICAL_CARDS,
        sentence_pairs=sentence_pairs,
    )

    if args.sync_android:
        android_asset = Path("../android-app/app/src/main/assets/seed_content.db")
        android_asset.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(args.output / "seed_content.db", android_asset)

    print(json.dumps(manifest, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
