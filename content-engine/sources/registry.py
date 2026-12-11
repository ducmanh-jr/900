"""Official open-data source and license registry for the TOEIC 990 Content Engine."""

from dataclasses import dataclass


@dataclass(frozen=True)
class LicenseSpec:
    id: str
    identifier: str
    name: str
    commercial_allowed: bool
    attribution_required: bool
    share_alike: bool
    source_url: str
    notes: str


@dataclass(frozen=True)
class SourceSpec:
    id: str
    name: str
    source_url: str
    version: str
    license_id: str
    attribution_text: str


LICENSES: dict[str, LicenseSpec] = {
    "cc-by-sa-4.0": LicenseSpec(
        id="cc-by-sa-4.0",
        identifier="CC-BY-SA-4.0",
        name="Creative Commons Attribution-ShareAlike 4.0 International",
        commercial_allowed=True,
        attribution_required=True,
        share_alike=True,
        source_url="https://creativecommons.org/licenses/by-sa/4.0/",
        notes="Requires attribution and ShareAlike for derivative datasets.",
    ),
    "cc-by-nc-sa-4.0": LicenseSpec(
        id="cc-by-nc-sa-4.0",
        identifier="CC-BY-NC-SA-4.0",
        name="Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International",
        commercial_allowed=False,
        attribution_required=True,
        share_alike=True,
        source_url="https://creativecommons.org/licenses/by-nc-sa/4.0/",
        notes="Free for educational and non-commercial use with attribution.",
    ),
    "cc-by-4.0": LicenseSpec(
        id="cc-by-4.0",
        identifier="CC-BY-4.0",
        name="Creative Commons Attribution 4.0 International",
        commercial_allowed=True,
        attribution_required=True,
        share_alike=False,
        source_url="https://creativecommons.org/licenses/by/4.0/",
        notes="Commercial use allowed with attribution.",
    ),
    "bsd-cmudict": LicenseSpec(
        id="bsd-cmudict",
        identifier="BSD-2-Clause",
        name="CMU Pronouncing Dictionary BSD-style License",
        commercial_allowed=True,
        attribution_required=True,
        share_alike=False,
        source_url="https://github.com/cmusphinx/cmudict/blob/master/LICENSE",
        notes="Permissive BSD-style license; retain copyright notice.",
    ),
    "cc-by-2.0-fr": LicenseSpec(
        id="cc-by-2.0-fr",
        identifier="CC-BY-2.0-FR",
        name="Creative Commons Attribution 2.0 France",
        commercial_allowed=True,
        attribution_required=True,
        share_alike=False,
        source_url="https://creativecommons.org/licenses/by/2.0/fr/",
        notes="Applies to Tatoeba text sentences; audio files carry per-file licenses.",
    ),
    "cc0-1.0": LicenseSpec(
        id="cc0-1.0",
        identifier="CC0-1.0",
        name="Creative Commons Zero v1.0 Universal",
        commercial_allowed=True,
        attribution_required=False,
        share_alike=False,
        source_url="https://creativecommons.org/publicdomain/zero/1.0/",
        notes="Public domain dedication.",
    ),
    "mit": LicenseSpec(
        id="mit",
        identifier="MIT",
        name="MIT License",
        commercial_allowed=True,
        attribution_required=True,
        share_alike=False,
        source_url="https://opensource.org/licenses/MIT",
        notes="Permissive MIT license; retain copyright and attribution.",
    ),
    "pexels": LicenseSpec(
        id="pexels",
        identifier="Pexels-License",
        name="Pexels Free Stock Photo License",
        commercial_allowed=True,
        attribution_required=False,
        share_alike=False,
        source_url="https://www.pexels.com/legal-pages/license/",
        notes="Free for personal and commercial use; attribution kept for provenance.",
    ),
}


SOURCES: dict[str, SourceSpec] = {
    "kaikki": SourceSpec(
        id="kaikki",
        name="Kaikki.org / Wiktionary English Extract",
        source_url="https://kaikki.org/dictionary/English/",
        version="2026-mvp",
        license_id="cc-by-sa-4.0",
        attribution_text="Dictionary definitions and examples derived from Wiktionary via Kaikki.org (CC BY-SA 4.0).",
    ),
    "oewn": SourceSpec(
        id="oewn",
        name="Open English WordNet",
        source_url="https://github.com/globalwordnet/english-wordnet",
        version="2024",
        license_id="cc-by-4.0",
        attribution_text="Semantic relations and synsets from Open English WordNet (CC BY 4.0).",
    ),
    "cmudict": SourceSpec(
        id="cmudict",
        name="CMU Pronouncing Dictionary",
        source_url="https://github.com/cmusphinx/cmudict",
        version="0.7b",
        license_id="bsd-cmudict",
        attribution_text="ARPABET pronunciations from the CMU Pronouncing Dictionary (Carnegie Mellon University).",
    ),
    "tatoeba": SourceSpec(
        id="tatoeba",
        name="Tatoeba Sentence Corpus",
        source_url="https://tatoeba.org/en/downloads",
        version="2026-mvp",
        license_id="cc-by-2.0-fr",
        attribution_text="Example sentences from Tatoeba.org contributors (CC BY 2.0 FR).",
    ),
    "curated": SourceSpec(
        id="curated",
        name="TOEIC 990 Curated Vietnamese Content",
        source_url="internal://curated-toeic-990",
        version="2.0.0",
        license_id="cc0-1.0",
        attribution_text="Original Vietnamese translations, paraphrases, grammar guides, and explanations authored for TOEIC 990 (not affiliated with ETS).",
    ),
    "tdict": SourceSpec(
        id="tdict",
        name="TDict English-Vietnamese Dictionary (pyhyper)",
        source_url="https://github.com/pyhyper/TDict",
        version="2026-git",
        license_id="mit",
        attribution_text="Tra từ & dịch câu hỗ trợ bởi TDict (https://github.com/pyhyper/TDict) của pyhyper (MIT License).",
    ),
    "google-10k": SourceSpec(
        id="google-10k",
        name="Google 10,000 English Frequency List",
        source_url="https://github.com/first20hours/google-10000-english",
        version="1.0",
        license_id="mit",
        attribution_text="Word frequency ranking from first20hours/google-10000-english (MIT License).",
    ),
    "vocab-flashcard": SourceSpec(
        id="vocab-flashcard",
        name="Oxford 3000 Visual Flashcard Dataset (dnizfor)",
        source_url="https://github.com/dnizfor/vocabulary-flashcard-dataset",
        version="1.0",
        license_id="mit",
        attribution_text="Contextual WebP illustrations & Oxford 3000 vocabulary from dnizfor/vocabulary-flashcard-dataset (MIT License).",
    ),
    "toeic-question-ocean": SourceSpec(
        id="toeic-question-ocean",
        name="TOEIC Question Ocean (Chun-Hsiung Luo)",
        source_url="https://github.com/kdeppaei/toeic-question-ocean",
        version="v5.2.0",
        license_id="mit",
        attribution_text="Original TOEIC-style simulation questions (Part 1-7) & workplace scenes from kdeppaei/toeic-question-ocean (MIT License). Not official ETS test materials.",
    ),
    "pexels-part1": SourceSpec(
        id="pexels-part1",
        name="Pexels Part 1 Workplace Photographs",
        source_url="https://www.pexels.com/legal-pages/license/",
        version="2026-07",
        license_id="pexels",
        attribution_text="5 workplace photographs (warehouse, airport, construction, delivery, station) licensed under Pexels License (Tiger Lily, Magic K, Artem Podrez, ready made).",
    ),
    "openjam": SourceSpec(
        id="openjam",
        name="Openjam Multilingual Word Forms (amirj4m)",
        source_url="https://github.com/amirj4m/openjam",
        version="0.3.0",
        license_id="mit",
        attribution_text="English inflected word_forms and irregular lemma mappings from amirj4m/openjam (MIT License).",
    ),
    "arasaac": SourceSpec(
        id="arasaac",
        name="ARASAAC Pictographic Dictionary",
        source_url="https://arasaac.org/",
        version="2026-api",
        license_id="cc-by-nc-sa-4.0",
        attribution_text="Pictograms by ARASAAC (https://arasaac.org/), Sergio Palao / Government of Aragon (CC BY-NC-SA 4.0).",
    ),
    "openmoji": SourceSpec(
        id="openmoji",
        name="OpenMoji Open-Source Emoji & Icon Library",
        source_url="https://openmoji.org/",
        version="15.1.0",
        license_id="cc-by-sa-4.0",
        attribution_text="Icons by OpenMoji (https://openmoji.org/), HfG Schwäbisch Gmünd (CC BY-SA 4.0).",
    ),
}
