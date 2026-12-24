#!/usr/bin/env python3
"""
Copies the eSpeak NG sources libqvoice-espeak.so is built from into
app/src/main/cpp/espeak-ng/, unchanged, from the pinned archive (D-070):

    python tools/native/vendor_espeak_ng.py <espeak-ng archive .zip>          # (re)vendor
    python tools/native/vendor_espeak_ng.py <espeak-ng archive .zip> --check  # compare only

The archive is csukuangfj/espeak-ng at the commit sherpa-onnx 1.13.8 builds
(the eSpeak NG data QVoice ships was compiled by that version), the same
file NOTICE.md lists as GPL corresponding source:
https://github.com/csukuangfj/espeak-ng/archive/ed530aa113046142eb5115cf2fc9157854d0ffe1.zip

Why vendored and not downloaded by CMake at build time: the download's
temporary extraction path on Windows ran past 260 characters inside the
owner's build folder (the archive holds 129-character paths), builds would
need the network, and the GPL source is then simply in this repository.

Standard library only.
"""
import hashlib
import os
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DEST = os.path.join(ROOT, "app", "src", "main", "cpp", "espeak-ng")
SHA256 = "e4e262cbe34f7fe21f91f1ba3397f2728e1f30eafbae7853f2b753a9ed13f0dd"
TOP = "espeak-ng-ed530aa113046142eb5115cf2fc9157854d0ffe1/"
# What the library needs: its C sources and headers, the public and compat
# headers, the Unicode tables (ucd-tools), and the licence texts.
KEEP = ("src/libespeak-ng/", "src/include/", "src/ucd-tools/src/", "COPYING", "src/ucd-tools/COPYING")
SKIP_SUFFIX = ("CMakeLists.txt", "Makefile.am", "config.h.in")


def wanted(name):
    rel = name[len(TOP):]
    if not name.startswith(TOP) or name.endswith("/") or rel.endswith(SKIP_SUFFIX):
        return None
    if rel in ("COPYING", "src/ucd-tools/COPYING") or any(rel.startswith(k) for k in KEEP if k.endswith("/")):
        return rel
    return None


def main():
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    archive, check = sys.argv[1], sys.argv[2:] == ["--check"]
    with open(archive, "rb") as fh:
        got = hashlib.sha256(fh.read()).hexdigest()
    if got != SHA256:
        sys.exit(f"{archive}: SHA-256 {got}, expected {SHA256}")
    expected = {}
    with zipfile.ZipFile(archive) as z:
        for info in z.infolist():
            rel = wanted(info.filename)
            if rel:
                expected[rel] = z.read(info)
    present = set()
    for base, _, files in os.walk(DEST):
        for f in files:
            rel = os.path.relpath(os.path.join(base, f), DEST).replace(os.sep, "/")
            if rel != "README.md":
                present.add(rel)
    if check:
        differ = [r for r, data in expected.items() if not os.path.isfile(os.path.join(DEST, r)) or open(os.path.join(DEST, r), "rb").read() != data]
        extra = sorted(present - set(expected))
        if differ or extra:
            sys.exit(f"vendored eSpeak NG differs from the archive: changed/missing {differ[:10]}, extra {extra[:10]}")
        print(f"vendored eSpeak NG matches the archive: {len(expected)} files")
        return
    for rel in present - set(expected):
        os.remove(os.path.join(DEST, rel))
    for rel, data in expected.items():
        path = os.path.join(DEST, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as fh:
            fh.write(data)
    print(f"vendored {len(expected)} files into {os.path.relpath(DEST, ROOT)}")


if __name__ == "__main__":
    main()
