#!/usr/bin/env bash
# Optional local developer gate; requires JDK 17+ and a Kotlin CLI distribution.
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
kotlin_bin=$(readlink -f "$(command -v kotlinc)")
lib="$(dirname "$(dirname "$kotlin_bin")")/lib"
mkdir "$work/parser" "$work/bad"
QVOICE_STAGE_SYNTAX_EXPORT="$work/staged" python3 -m unittest test_pack_abbreviation_integration.AbbreviationTests.test_full_synthetic_stage -v
javac -proc:none -cp "$lib/*" -d "$work/parser" StagedKotlinSyntax.java
java -cp "$work/parser:$lib/*" StagedKotlinSyntax "$work/staged"
# Negative control: recreate V's exact malformed generated statement.
python3 - "$work" <<'PY'
import sys
from pathlib import Path
work=Path(sys.argv[1]); source=next((work/'staged').rglob('RuntimeInstrumentation.kt')).read_text(encoding='utf-8')
old='report.put("phase","private-abbreviation")\n            report.put("abbreviation",AbbreviationChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)'
assert source.count(old)==1
(work/'bad'/'RuntimeInstrumentation.kt').write_text(source.replace(old,old.replace('\n',r'\n')),encoding='utf-8')
PY
set +e
java -cp "$work/parser:$lib/*" StagedKotlinSyntax "$work/bad"
code=$?
set -e
if [[ "$code" != 1 ]]; then echo 'Negative syntax control failed' >&2; exit 1; fi
echo 'PASS: original V malformed Kotlin is rejected'
