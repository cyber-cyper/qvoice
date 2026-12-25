#!/usr/bin/env python3
"""
Writes app/src/main/assets/everyvoice/urdu.txt: how QVoice turns Urdu written
in its own script into the Devanagari the Urdu voice learned (D-075).

    pip install wordfreq numpy scipy
    git clone https://github.com/libindic/indic-trans   # at 0287fa62289968f0ce06cbe2df61cfadf4088c75
    python3 make_urdu.py <indic-trans folder>

Urdu script leaves out short vowels, so a letter-by-letter exchange is not
enough. Four things go into the file:
1. words: the 22,000 commonest Urdu words (wordfreq). indic-trans's letter
   model proposes up to twelve spellings of each; the one that is both likely
   and common in Hindi (wordfreq again) wins;
2. words_by_hand.txt: corrections, read through by eye, commonest first;
3. further words, from common Hindi words written in Urdu letters, which
   works almost mechanically in that direction;
4. rules for all other words, learned from 1 and 3: for each letter the
   longest known surroundings decide how it is written.
Endings and run-together words are handled in the app (UrduScript.kt), from
the lists at the top of the file.

indic-trans (Irshad Ahmad Bhat, AGPL-3.0) runs only here, not in the app.
Its weights are Python pickles, which could hold programs: they are read with
a reader that accepts nothing but arrays.
wordfreq (Robyn Speer, Apache-2.0; its data CC BY-SA 4.0), so urdu.txt is
CC BY-SA 4.0 too.
"""
import collections, heapq, json, math, os, pickle, random, re, sys, unicodedata
import numpy as np
from numpy.lib import format as npy
from wordfreq import get_frequency_dict

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
OUT = os.path.join(ROOT, "app/src/main/assets/everyvoice/urdu.txt")
TEST = os.path.join(ROOT, "app/src/test/resources/everyvoice/urdu_words.tsv")
LETTERS = "\u0621-\u063a\u0641-\u064a\u0674-\u06d3"

# ---- indic-trans's model ----

ARRAYS = {("numpy", "ndarray"), ("numpy", "dtype"), ("numpy.core.multiarray", "_reconstruct"), ("numpy.core.multiarray", "scalar"),
          ("scipy.sparse.csc", "csc_matrix"), ("scipy.sparse.csr", "csr_matrix"), ("_codecs", "encode")}


class ArraysOnly(pickle.Unpickler):
    def find_class(self, module, name):
        if (module, name) not in ARRAYS:
            raise pickle.UnpicklingError(f"refused {module}.{name}")
        return super().find_class({"scipy.sparse.csr": "scipy.sparse", "scipy.sparse.csc": "scipy.sparse", "numpy.core.multiarray": "numpy._core.multiarray"}.get(module, module), name)


def read(path):
    with open(path, "rb") as f:
        header = npy.read_array_header_1_0 if npy.read_magic(f) == (1, 0) else npy.read_array_header_2_0
        if header(f)[2].hasobject:
            return ArraysOnly(f, encoding="latin1").load()
        f.seek(0)
        return np.load(f, allow_pickle=False)


class Model:
    def __init__(self, folder):
        d = os.path.join(folder, "indictrans", "models", "urd-hin")
        names = read(f"{d}/classes.npy").ravel()[0]
        self.classes = [names[i].decode() for i in range(len(names))]
        self.weights = read(f"{d}/coef.npy").ravel()[0].astype(np.float64).tocsc()
        self.first, self.next, self.last = (read(f"{d}/intercept_{x}.npy").astype(np.float64) for x in ("init", "trans", "final"))
        with open(f"{d}/sparse.vec", encoding="utf-8") as f:
            self.features = json.load(f)

    def spellings(self, letters, k=12):
        """The k likeliest [(score, class per letter)], by beam search."""
        c = ["_"] * 4 + letters + ["_"] * 4
        s = np.zeros((len(letters), len(self.classes)))
        for i in range(len(letters)):
            u = c[i : i + 9]
            for j, v in enumerate(u + ["|".join(g) for n in range(2, 5) for g in zip(*[u[m:] for m in range(n)])]):
                x = self.features[j].get(v)
                if x is not None:
                    a, b = self.weights.indptr[x : x + 2]
                    s[i][self.weights.indices[a:b]] += self.weights.data[a:b]
        beams = heapq.nlargest(60, [(s[0][x] + self.first[x], (x,)) for x in range(len(self.classes))])
        for i in range(1, len(letters)):
            wider = []
            for score, path in beams:
                v = score + self.next[path[-1]] + s[i]
                wider += [(v[x], path + (int(x),)) for x in np.argpartition(-v, 12)[:12]]
            beams = heapq.nlargest(60, wider)
        beams = heapq.nlargest(k, [(score + self.last[p[-1]], p) for score, p in beams])
        return [(score, [self.classes[x] for x in p]) for score, p in beams]


# ---- spelling ----

CONSONANTS = dict(zip("kKgGfcCjJFtTdDNwWxXnpPbBmyrlvSRsh", "कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह"))
VOWELS = dict(A="आ", i="इ", I="ई", u="उ", U="ऊ", q="ऋ", e="ए", E="ऐ", o="ओ", O="औ", a="अ")
SIGNS = dict(zip("आइईउऊऋएऐओऔऑऍ", "ािीुूृेैोौॉॅ"))
VIRAMA = "्"
# The Urdu letter says which dotted consonant it is; Hindi often leaves the dot out.
DOTTED = {"خ": "K", "غ": "g", "ق": "k", "ز": "j", "ذ": "j", "ض": "j", "ظ": "j", "ژ": "j", "ف": "P"}


def fragment(wx):
    """One of the model's classes ("KZu", in the WX notation) in Devanagari; a consonant without a vowel keeps its virama."""
    out, i = "", 0
    while i < len(wx):
        c = wx[i]
        dot = wx[i + 1 : i + 2]
        if c in CONSONANTS:
            out += CONSONANTS[c] + ("़" if dot == "Z" else "") + VIRAMA
            i += dot == "Z"
        elif c in "OE" and dot == "Y":
            out, i = join(out, {"O": "ऑ", "E": "ऍ"}[c]), i + 1
        elif c in VOWELS:
            out = join(out, VOWELS[c])
            i += dot == "V"
        elif c in "MzH":
            out += {"M": "ं", "z": "ँ", "H": "ः"}[c]
        i += 1
    return unicodedata.normalize("NFC", out)


def join(a, b):
    """UrduScript.join in the app."""
    if a.endswith(VIRAMA) and b[:1] == "अ":
        return a[:-1] + b[1:]
    if a.endswith(VIRAMA) and b[:1] in SIGNS:
        return a[:-1] + SIGNS[b[0]] + b[1:]
    return a + b


def word(fragments):
    out = ""
    for f in fragments:
        out = join(out, f)
    return unicodedata.normalize("NFC", out[:-1] if out.endswith(VIRAMA) else out)


def normal(t):
    """UrduScript.normal in the app."""
    t = unicodedata.normalize("NFKC", t)
    for a, b in ("كک", "يی", "ىی", "هہ", "ۃت", "ەہ"):
        t = t.replace(a, b)
    t = re.sub("([^کگچجٹڈتدپبڑ])ھ", r"\1ہ", t).replace("ئئ", "ئی")
    return re.sub("[\u064b-\u065b\u0670\u0640\u200b-\u200f]", "", t)


def letters_of(w):
    return re.findall(".ھ?", w)


def loose(d):
    """Hindi writes dots and nasals loosely: spellings that differ only there count as one."""
    d = unicodedata.normalize("NFD", d).replace("़", "").replace("ँ", "ं")
    return re.sub("[ङञणनम]्(?=[क-म])", "ं", d)


# ---- Hindi words in Urdu letters ----

HINDI = {"क": "ک", "ख": "کھ", "ग": "گ", "घ": "گھ", "च": "چ", "छ": "چھ", "ज": "ج", "झ": "جھ", "ट": "ٹ", "ठ": "ٹھ", "ड": "ڈ", "ढ": "ڈھ", "त": "ت", "थ": "تھ", "द": "د",
         "ध": "دھ", "न": "ن", "प": "پ", "फ": "پھ", "ब": "ب", "भ": "بھ", "म": "م", "य": "ی", "र": "ر", "ल": "ل", "व": "و", "श": "ش", "स": "س", "ह": "ہ",
         "क़": "ق", "ख़": "خ", "ग़": "غ", "ज़": "ز", "फ़": "ف", "ड़": "ڑ", "ढ़": "ڑھ"}
HINDI = {unicodedata.normalize("NFD", k): v for k, v in HINDI.items()}
LONG = {"ा": ("ا", "आ"), "ी": ("ی", "ई"), "ू": ("و", "ऊ"), "े": ("ی", "ए"), "ै": ("ی", "ऐ"), "ो": ("و", "ओ"), "ौ": ("و", "औ"), "ॉ": ("ا", "ऑ")}


def in_urdu(hindi):
    """[(Urdu letter, fragment)] of a Hindi word, or None (Sanskrit letters; long vowels at the start need two letters)."""
    t = re.findall(".़?", unicodedata.normalize("NFD", hindi))
    out, i = [], 0
    while i < len(t):
        c, n, last = t[i], t[i + 1] if i + 1 < len(t) else "", i + 1 == len(t)
        if c in HINDI:
            body = c
            if n == VIRAMA and t[i + 2 : i + 3] == [c]:  # a doubled consonant is one letter in Urdu
                body, i = c + VIRAMA + c, i + 2
                n = t[i + 1] if i + 1 < len(t) else ""
            if n == VIRAMA or n in ("ि", "ु"):
                out.append((HINDI[c], body + n))
                i += 1
            elif n in LONG:
                u, v = LONG[n]
                out += [(HINDI[c], body + VIRAMA), ("ے" if n in "ेै" and i + 2 == len(t) else u, v)]
                i += 1
            else:
                out.append((HINDI[c], body))
        elif not out and c in "अइउआऑ":
            out.append(("آ" if c in "आऑ" else "ا", c))
        elif out and c in "ईएऐ":
            out += [("ئ", ""), ("ے" if last and c != "ई" else "ی", c)]
        elif out and c == "आ":
            out.append(("ا" if out[-1][0] == "ی" else "آ", c))
        elif out and c in "ंँ":
            out.append(("ں" if last else "ن", c))
        else:
            return None
        i += 1
    return [(u, unicodedata.normalize("NFC", f)) for u, f in out]


# ---- rules ----

# (letters before, letters after, how the previous letter ended), narrow to wide. UrduScript.SHAPES in the app.
SHAPES = [(0, 0, 0), (0, 0, 1), (0, 1, 0), (0, 1, 1), (1, 1, 1), (0, 2, 1), (1, 2, 1), (2, 1, 1), (2, 2, 1), (1, 3, 1), (2, 3, 1), (3, 2, 1), (3, 3, 1), (4, 4, 1)]


def ending_of(f):
    if not f:
        return "_"
    c = f[-1]
    return "C" if c == VIRAMA else "i" if c in "िइ" else "u" if c in "ुउ" else "a" if "क" <= c <= "ह" or "क़" <= c <= "य़" or c in "़अ" else "V"


def keys(l, i, before):
    q = ["#"] * 4 + l + ["#"] * 4
    j = i + 4
    return [chr(65 + k) + "".join(q[j - a : j]) + "<" + q[j] + ">" + "".join(q[j + 1 : j + 1 + b]) + (before if s else "") for k, (a, b, s) in enumerate(SHAPES)]


def learn(data, least):
    seen, narrower = collections.defaultdict(collections.Counter), {}
    for l, fragments, weight in data:
        before = "^"
        for i, f in enumerate(fragments):
            ks = keys(l, i, before)
            for k, x in enumerate(ks):
                seen[x][f] += weight
                narrower[x] = ks[:k]
            before = ending_of(f)
    rules = {}
    for x in sorted(seen):  # "A…" before "B…": narrow before wide
        if x[0] == "A" or sum(seen[x].values()) >= least:
            f = min(seen[x], key=lambda f: (-seen[x][f], f))
            if f != next((rules[y] for y in reversed(narrower[x]) if y in rules), None):
                rules[x] = f
    return rules


def by_rules(rules, w):
    out, before, l = [], "^", letters_of(w)
    for i in range(len(l)):
        f = next((rules[x] for x in reversed(keys(l, i, before)) if x in rules), "")
        out.append(f)
        before = ending_of(f)
    return word(out)


# ---- the lists the app uses for endings and run-together words ----

ENDINGS = ("ی=ई ے=ए ا=आ و=ओ وں=ओं یں=एं نا=ना نے=ने نی=नी نیں=नीं تا=ता تے=ते تی=ती تیں=तीं کر=कर گا=गा گے=गे گی=गी یا=या ات=आत یات=इयात ین=ईन یہ=इया ئے=ए ئیں=एं ؤں=ओं ؤ=ओ ئی=ई "
           "ئیے=इए ز=ज़ انہ=आना ائی=आई پن=पन دار=दार یت=इयत والا=|वाला والے=|वाले والی=|वाली").split()
FIRST = "پر کا کی کے کو نے سے میں اور تو جو کر ہے ہیں یہ وہ اس ان نہ ہو جا آ بد دو ایک اب جب ہر بے".split()
LAST = ("کا کی کے کو نے سے میں تک پر ہے ہیں تھا تھی تھے گا گی گے گیا گئی گئے گئیں رہا رہی رہے کر لیا لی لیے لئے دیا دی دیے دیں ہوا ہوئی ہوئے جائے جائیں جاتا جاتی جاتے "
        "سکتا سکتی سکتے سکے چکا چکی چکے والا والی والے ہو بھی ہی کہ صاحب شریف خان").split()


def endings():
    return {normal(a): b.replace("|", " ") for a, b in (e.split("=") for e in ENDINGS)}


def consonant(c):
    return "क" <= c <= "ह" or "क़" <= c <= "य़" or c == "़"


def add(stem, ending):
    if stem.endswith("ी") and ending[0] in "एओआ":  # लड़की + ओं = लड़कियों
        return stem[:-1] + ("ि" + ending if ending[0] == "ए" else "िय" + SIGNS[ending[0]] + ending[1:])
    if ending[0] in SIGNS and consonant(stem[-1]):
        return stem + SIGNS[ending[0]] + ending[1:]
    return stem + ending


def say(w, words, rules, ends):
    """UrduScript.word in the app: table, ending, two words, rules."""
    if w in words:
        return words[w], "table"
    if w.endswith("یاں") and words.get(w[:-2], "").endswith("ी"):
        return words[w[:-2]][:-1] + "ियाँ", "ending"
    for n in range(1, min(4, len(w) - 2) + 1):
        if w[-n:] in ends and w[:-n] in words:
            return add(words[w[:-n]], ends[w[-n:]]), "ending"
    if w.endswith("یوں") and words.get(w[:-2], "").endswith("ी"):
        return words[w[:-2]][:-1] + "ियों", "ending"
    for i in range(2, len(w)):
        a, b = w[:i], w[i:]
        if b in LAST and a in words and (len(a) > 2 or a in FIRST):
            return words[a] + " " + words[b], "split"
    for i in range(1, len(w) - 2):
        a, b = w[:i], w[i:]
        if a in FIRST and b in words and b[0] not in "ھںئؤ":
            return words[a] + " " + words[b], "split"
    return by_rules(rules, w), "rules"


def main():
    model = Model(sys.argv[1])
    urdu, hindi = get_frequency_dict("ur", "best"), get_frequency_dict("hi", "best")
    common = collections.Counter()
    for w, f in hindi.items():
        common[loose(w)] += f
    words, data = {}, []
    for w in urdu:  # commonest first
        n = normal(w)
        if n in words or not re.fullmatch(f"[{LETTERS}]+", n):
            continue
        l, best = letters_of(n), None
        found = model.spellings(l)
        for score, classes in found:
            fs = [fragment(re.sub(DOTTED[x[0]] + "(?!Z)", DOTTED[x[0]] + "Z", c) if x[0] in DOTTED else c) for x, c in zip(l, classes)]
            d = word(fs)
            f = common.get(loose(d), 0)
            v = score - found[0][0] + 1.5 * math.log(f + 3e-8)
            if best is None or v > best[0]:
                best = (v, d, fs, f)
        if best[1]:
            words[n] = best[1]
            data.append((l, best[2], 3 if best[3] else 1))
    print("Urdu words", len(words))
    by_hand = {}
    for t in open(os.path.join(HERE, "words_by_hand.txt"), encoding="utf-8").read().split():
        a, b = t.split("=")
        if b:
            by_hand[normal(a)] = b.replace("|", " ")
    more = {}
    for w in hindi:
        x = in_urdu(w) if re.fullmatch("[\u0901-\u094d\u0958-\u095f]{2,}", w) else None
        u = normal("".join(a for a, _ in x)) if x else ""
        if x and u not in words and u not in more:
            more[u] = unicodedata.normalize("NFC", w)
            data.append(([a for a, _ in x], [b for _, b in x], 3))
    print("further Hindi words", len(more))
    ends = endings()

    # How good are rare words? Learn without some of them, then compare.
    random.seed(2)
    rare = list(words)[8000:]
    random.shuffle(rare)
    held = set(rare[:2200])
    known = {**{k: v for k, v in words.items() if k not in held}, **by_hand}
    rules = learn([x for x in data if "".join(x[0]) not in held], 6)
    right = collections.defaultdict(list)
    for w in sorted(held - set(by_hand)):
        d, how = say(w, known, rules, ends)
        right[how].append(loose(d.replace(" ", "")) == loose(words[w].replace(" ", "")))
    print("held-out words written alike:", {k: f"{sum(v)}/{len(v)}" for k, v in right.items()})

    words = {**more, **words, **by_hand}
    rules = learn(data, 6)
    # A word that comes out the same without its line doesn't need one.
    needed = {w: d for w, d in words.items() if len(w) < 3 or by_rules(rules, w) != d}
    print("lines", len(needed), "of", len(words), "rules", len(rules))
    # Endings and splits look words up, so say which ones the rules get right: a bare word.
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Urdu script -> Devanagari for QVoice's Urdu voice. Written by tools/urdu/make_urdu.py; don't edit, see there.\n"
                "# CC BY-SA 4.0. Word frequencies: wordfreq by Robyn Speer (CC BY-SA 4.0); spellings proposed by indic-trans, Irshad Ahmad Bhat.\n")
        f.write("E " + " ".join(f"{a}={b.replace(' ', '|')}" for a, b in ends.items()) + "\n")
        f.write("F " + " ".join(map(normal, FIRST)) + "\nL " + " ".join(map(normal, LAST)) + "\n")
        for w in sorted(words):
            f.write(f"{w}\t{words[w]}\n" if w in needed else f"{w}\n")
        f.write("R\n")
        for x in sorted(rules):
            f.write(f"{x}\t{rules[x]}\n")
    unseen = [w + e for w in rare[:300] for e in ("وں", "ی")] + [w + w[-2:] for w in rare[300:700]] + ["کرتاتھا", "اورمیری", "پکارتی", "لڑکیاں", "لڑکیوں", "کھڑکیاں", "رکھو"]
    with open(TEST, "w", encoding="utf-8", newline="\n") as f:
        f.write("# word, how, spelling: tools/urdu/make_urdu.py's own answers, for UrduScriptTest\n")
        for w in dict.fromkeys(map(normal, rare[700:1000] + unseen)):
            d, how = say(w, words, rules, ends)
            f.write(f"{w}\t{how}\t{d}\n")
    print(os.path.getsize(OUT), "bytes")


if __name__ == "__main__":
    main()
