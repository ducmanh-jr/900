"""Convert CMUdict ARPABET phoneme sequences into standard IPA notation."""

import re

ARPABET_TO_IPA: dict[str, str] = {
    # Vowels (monophthongs & diphthongs)
    "AA": "ɑ",
    "AE": "æ",
    "AH": "ʌ",
    "AO": "ɔ",
    "AW": "aʊ",
    "AY": "aɪ",
    "EH": "ɛ",
    "ER": "ɝ",
    "EY": "eɪ",
    "IH": "ɪ",
    "IY": "i",
    "OW": "oʊ",
    "OY": "ɔɪ",
    "UH": "ʊ",
    "UW": "u",
    # Consonants
    "B": "b",
    "CH": "tʃ",
    "D": "d",
    "DH": "ð",
    "F": "f",
    "G": "ɡ",
    "HH": "h",
    "JH": "dʒ",
    "K": "k",
    "L": "l",
    "M": "m",
    "N": "n",
    "NG": "ŋ",
    "P": "p",
    "R": "ɹ",
    "S": "s",
    "SH": "ʃ",
    "T": "t",
    "TH": "θ",
    "V": "v",
    "W": "w",
    "Y": "j",
    "Z": "z",
    "ZH": "ʒ",
}

_STRESS_RE = re.compile(r"^([A-Z]+)([012]?)$")


def arpabet_to_ipa(arpabet_seq: str) -> str:
    """Convert an ARPABET string (e.g. 'N IH0 G OW1 SH IY0 EY2 T') to '/nɪˈɡoʊʃiˌeɪt/'."""
    tokens = arpabet_seq.strip().split()
    if not tokens:
        return ""

    ipa_parts: list[str] = []
    for token in tokens:
        match = _STRESS_RE.match(token.upper())
        if not match:
            continue
        phoneme, stress = match.groups()

        # Unstressed AH maps to schwa (ə)
        if phoneme == "AH" and stress == "0":
            ipa_char = "ə"
        elif phoneme == "ER" and stress == "0":
            ipa_char = "ɚ"
        else:
            ipa_char = ARPABET_TO_IPA.get(phoneme, phoneme.lower())

        if stress == "1":
            ipa_parts.append(f"ˈ{ipa_char}")
        elif stress == "2":
            ipa_parts.append(f"ˌ{ipa_char}")
        else:
            ipa_parts.append(ipa_char)

    return f"/{''.join(ipa_parts)}/"
