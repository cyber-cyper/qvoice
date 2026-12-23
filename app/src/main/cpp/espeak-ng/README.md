# eSpeak NG sources (vendored, unchanged)

The C sources libqvoice-espeak.so is built from (roadmap L5, D-070): eSpeak NG
1.52.0.1 as csukuangfj/espeak-ng commit `ed530aa113046142eb5115cf2fc9157854d0ffe1`,
the commit sherpa-onnx 1.13.8 builds, so the eSpeak NG data QVoice ships
(compiled by that version) is read by the code it was made for.

- Archive: https://github.com/csukuangfj/espeak-ng/archive/ed530aa113046142eb5115cf2fc9157854d0ffe1.zip
  (SHA-256 `e4e262cbe34f7fe21f91f1ba3397f2728e1f30eafbae7853f2b753a9ed13f0dd`,
  the same file NOTICE.md lists as GPL corresponding source).
- Kept: `src/libespeak-ng/`, `src/include/`, `src/ucd-tools/src/`, and the
  licence texts. Left out: the build system (QVoice's own `../CMakeLists.txt`
  lists the files), data sources, docs, tests, the command-line tool.
- Licence: GPL-3.0-or-later (`COPYING`; ucd-tools: `src/ucd-tools/COPYING`).
- Not modified. To check, or to vendor another commit:
  `python tools/native/vendor_espeak_ng.py <archive.zip> --check`
