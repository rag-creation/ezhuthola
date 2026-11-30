#!/usr/bin/env python3
"""Make en_pairs.tsv: English word pairs for next-word suggestions on day one.

Counts which word comes right after which in Tatoeba's English sentences
(https://tatoeba.org, CC BY 2.0 FR), short everyday sentences like "I need to go home".
Only the counts are shipped, never the sentences:  previous<TAB>next<TAB>count.

Rules, the same as the keyboard's own learning (NextWords.lastPair):
- only two words right next to each other, nothing in between (no "Hi. I", no numbers);
- names are left out (Tatoeba is full of Tom and Mary): a word that is mostly written with a
  capital inside a sentence is a name, and no pair with it is kept;
- I, I'm, I'll… keep their capital, every other word is lowercase;
- nothing a keyboard should offer by itself: sexual words, swear words (en_quiet_words.txt),
  and "kill/hang/shoot" followed by myself, yourself, himself...

Usage: python3 tools/make_en_pairs.py eng_sentences.tsv
(eng_sentences.tsv from https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2,
unpacked; the "Make English pairs" workflow does all of this.)
"""
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

PER_WORD = 6        # next words kept for each previous word
MIN_COUNT = 3       # a pair seen fewer times is noise
MAX_PAIRS = 60_000  # about 1 MB

# Never offered by a keyboard on its own, whatever the sentences say.
NEVER = {
    "sex", "sexual", "sexy", "anal", "porn", "naked", "nude", "penis", "vagina", "dick", "cock",
    "pussy", "boobs", "tits", "orgasm", "condom", "condoms", "rape", "raped", "rapist", "horny",
    "masturbate", "erection", "fuck", "fucking", "fucked", "shit", "bitch", "bastard", "slut",
    "whore", "nigger", "faggot", "retard", "cunt", "suicide",
}
HARM = {"kill", "kills", "killed", "killing", "hang", "hanged", "hanging", "shoot", "shot",
        "drown", "drowned", "poison", "poisoned", "stab", "stabbed", "cut", "hurt", "harm"}
SELF = {"myself", "yourself", "himself", "herself", "themselves", "ourselves", "yourselves", "oneself"}

quiet_file = Path(__file__).resolve().parent.parent / "app/src/main/assets/en_quiet_words.txt"
NEVER |= {l.strip().lower() for l in open(quiet_file, encoding="utf-8") if l.strip() and not l.startswith("#")}

WORD = re.compile(r"[A-Za-z]+(?:'[A-Za-z]+)?")
# Chunks of a sentence with no punctuation inside: pairs never cross a comma or a full stop.
CHUNK = re.compile(r"[A-Za-z' ]+")

sentences = []
for line in open(sys.argv[1], encoding="utf-8"):
    parts = line.rstrip("\n").split("\t")
    if len(parts) >= 3:
        sentences.append(parts[2].replace("’", "'"))

# Pass 1: which words are names? Count capitalised vs small uses inside sentences.
capital, small = Counter(), Counter()
for s in sentences:
    words = WORD.findall(s)
    for w in words[1:]:  # the first word of a sentence always has a capital
        (capital if w[0].isupper() else small)[w.lower()] += 1


def is_i(w: str) -> bool:
    return w == "i" or w.startswith("i'")


def is_name(w: str) -> bool:
    return not is_i(w) and capital[w] > small[w]


def shape(w: str) -> str:
    return w[0].upper() + w[1:] if is_i(w) else w


# Pass 2: count pairs.
pairs = defaultdict(Counter)
for s in sentences:
    for chunk in CHUNK.findall(s):
        words = [w.lower() for w in chunk.split() if WORD.fullmatch(w)]
        if len(words) != len(chunk.split()):
            continue  # a stray apostrophe or similar: skip the chunk
        for a, b in zip(words, words[1:]):
            if is_name(a) or is_name(b) or len(a) > 30 or len(b) > 30:
                continue
            if a in NEVER or b in NEVER or (a in HARM and b in SELF):
                continue
            pairs[a][shape(b)] += 1

rows = []
for a, after in pairs.items():
    for b, n in after.most_common(PER_WORD):
        if n >= MIN_COUNT:
            rows.append((n, a, b))
rows.sort(key=lambda r: (-r[0], r[1], r[2]))
rows = rows[:MAX_PAIRS]

out = Path(__file__).resolve().parent.parent / "app/src/main/assets/en_pairs.tsv"
with open(out, "w", encoding="utf-8") as f:
    for n, a, b in sorted(rows, key=lambda r: (r[1], -r[0], r[2])):
        f.write(f"{a}\t{b}\t{n}\n")
print(f"{len(sentences)} sentences, {len(rows)} pairs written to {out.name}")
