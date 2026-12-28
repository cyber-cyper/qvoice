#!/usr/bin/env python3
"""
Arabic is written without its short vowels; Piper's Arabic voice needs them
(D-080). The reference for engine/arabic/ArabicVowels.kt, used by make_packs.py
to check the voice:

    arabic_vowels.py <piper1-gpl>
        writes app/src/test/resources/piper/arabic.tsv: texts, what the model
        gets and answers, and the text the voice reads.

The model is libtashkeel (github.com/mush42/libtashkeel, MIT), as Piper ships
and uses it. Different from Piper on purpose:
- marks somebody wrote stay (the model may answer others: كُتّاب became كِتَّاب);
- the doubling mark goes first: eSpeak NG drops a vowel written before it, and
  Unicode's normal form writes it that way;
- where the voice pauses, the last word loses its ending, as Arabic is read
  aloud (waqf): "al-madrasa", not "al-madrasati". Endings are also what the
  model gets wrong most. "-an" stays: everybody says "shukran", not "shukra";
- joined and ligature forms, ٱ and the stretching line are written plainly, and
  اً as ًا, which is how the model writes it;
- a few everyday words with only one reading, which it gets wrong when they
  stand alone, are in WORDS.
"""
import json, os, re, sys, unicodedata

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SHADDA, SUKUN, TANWIN_FATH = "\u0651", "\u0652", "\u064b"
MARKS = "\u064b\u064c\u064d\u064e\u064f\u0650\u0651\u0652"
ENDINGS = MARKS[1:6]
# thank you, hello, how many, Dubai
WORDS = {"شكرا": "شُكْرًا", "مرحبا": "مَرْحَبًا", "كم": "كَمْ", "دبي": "دُبَيّ"}
PAUSE = set(".!?\u060c\u061b\u061f\u2026:;,\n")


def plain(text):
    text = re.sub("[\ufb50-\ufdff\ufe70-\ufefc]", lambda m: unicodedata.normalize("NFKC", m.group()), text)
    text = re.sub("[\u0627\u0648\u064a][\u0653-\u0655]", lambda m: unicodedata.normalize("NFC", m.group()), text)
    text = text.replace("\u0671", "\u0627").replace("\u0640", "")
    return re.sub("([\u0627\u0649])\u064b", "\u064b\\1", text)


def is_letter(c):
    return "\u0621" <= c <= "\u064a" or "\u066e" <= c <= "\u06d3"


class Vowels:
    def __init__(self, folder):
        import onnxruntime
        load = lambda n: json.load(open(f"{folder}/{n}_id_map.json", encoding="utf-8"))
        self.letters, self.hints = load("input"), load("hint")
        self.targets = {i: c for c, i in load("target").items()}
        self.session = onnxruntime.InferenceSession(f"{folder}/model.onnx")

    def ask(self, text):
        """[[char, id or -1, marks written]], the ids of the model's answers."""
        rows = []
        for c in plain(text):
            if c in MARKS:
                if rows:
                    rows[-1][2] += c
            else:
                rows.append([c, 2 if c in "0123456789٠١٢٣٤٥٦٧٨٩" else self.letters.get(c, -1) if c != "_" else -1, ""])
        for r in rows:
            r[2] = (SHADDA if SHADDA in r[2] else "") + next((m for m in r[2] if m != SHADDA), "")
        known = [r for r in rows if r[1] >= 0]
        if not known:
            return rows, [], [], []
        import numpy as np
        ids, hints = [r[1] for r in known], [self.hints.get(r[2], 1) for r in known]
        logits = self.session.run(["logits"], {"char_inputs": np.array([ids], np.int64), "diac_inputs": np.array([hints], np.int64), "input_lengths": np.array([len(ids)], np.int64)})[0]
        return rows, ids, hints, logits[0].argmax(-1).tolist()

    def __call__(self, text):
        rows, _, _, answers = self.ask(text)
        return compose(rows, [self.targets[a].replace("_", "") for a in answers])


def compose(rows, answers):
    answers, out = iter(answers), []  # out: [char, marks, whether the model chose them]
    for c, i, written in rows:
        said = next(answers) if i >= 0 else ""
        if not is_letter(c):
            out.append([c, written, False])
        elif written == SHADDA:
            out.append([c, SHADDA + said.replace(SHADDA, "").replace(SUKUN, ""), True])
        else:
            out.append([c, written or said, not written])
    i = 0
    while i < len(out):
        if not is_letter(out[i][0]):
            i += 1
            continue
        start = i
        while i < len(out) and is_letter(out[i][0]):
            i += 1
        known = WORDS.get("".join(r[0] for r in out[start:i]))
        if known and not any(r[2] for r in rows[start:i]):
            out[start:i] = [[c, m, False] for c, m in re.findall(f"([^{MARKS}])([{MARKS}]*)", known)]
        # Quotes and brackets may stand between the word and the pause.
        after = next((r[0] for r in out[i:] if not (r[0] in ' "\u00bb\u201d\u2019)]\'')), "\n")
        if after in PAUSE:
            pause(out, start, i - 1)
    return "".join(c + m for c, m, _ in out)


def pause(out, start, last):
    """The last word before a pause, in place."""
    c, marks, ours = out[last]
    if not ours or last == start:  # one letter alone: its vowel is all there is
        return
    if c == "\u0629":  # madrasatun: madrasah
        out[last] = ["\u0647", "", True]
    else:
        out[last][1] = "".join(m for m in marks if m not in ENDINGS)


TEXTS = [
    "ذهب الولد إلى المدرسة. الجو جميل اليوم، والشمس مشرقة!",
    "العدد 25 و ٢٥ في WhatsApp: 10:30 مساءً.",
    "هل تتكلم العربية؟ نعم، قليلا",
    "قرأت كتاباً جديداً. كان هدىً للناس، وحقا جزاءً. شكرا",
    "كُتّاب العِلم عَلَّمَ الْحَقَّ. كتبَ. كتابٌ!",
    "قال: «هذا بيت كبير». (وهو قديم)",
    "\u0671لكتاب كـــبير \ufef7ن \ufdf2 هــذا\u0670",
    "يولد جميع الناس أحرارا متساوين في الكرامة والحقوق، وقد وهبوا عقلا وضميرا وعليهم أن يعامل بعضهم بعضا بروح الإخاء.",
    "پاريس وفيديو _ گوگل",
    "ا\u0654حمد\nو",
    "... 123 abc ؟",
    "شكرا! مرحبا بكم في دبي. كم الساعة؟",
    "لديك رسالة جديدة",
]


def main(piper):
    v = Vowels(f"{piper}/src/piper_tts/tashkeel")
    path = f"{ROOT}/app/src/test/resources/piper/arabic.tsv"
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Made by tools/piper/arabic_vowels.py. Text, letters and marks for the model, its answers, the text to speak; as Unicode escapes.\n")
        for t in TEXTS:
            _, ids, hints, answers = v.ask(t)
            esc = lambda s: s.encode("unicode_escape").decode()
            f.write("\t".join([esc(t), *(" ".join(map(str, x)) for x in (ids, hints, answers)), esc(v(t))]) + "\n")
            print(t, "\n   ", v(t))


if __name__ == "__main__":
    main(sys.argv[1])
