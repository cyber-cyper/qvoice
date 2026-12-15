$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$snapshot = Join-Path $work 'snapshot-20261211-152937'
if (-not (Test-Path -LiteralPath $py -PathType Leaf)) { throw 'Existing Python environment missing' }
if (-not (Test-Path -LiteralPath $snapshot -PathType Container)) { throw 'Existing snapshot missing' }
$zip = Get-ChildItem -LiteralPath "$env:USERPROFILE\Downloads" -File | Where-Object { $_.Name -match '^QVoice-slice32B1D-pre-src( \(\d+\))?\.zip$' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $zip) { throw 'Download QVoice-slice32B1D-pre-src.zip first.' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B1D-pre-$stamp"
Expand-Archive -LiteralPath $zip.FullName -DestinationPath $source
Set-Location "$source\QVoice"
& $py -m unittest discover -s tools/indic -v
if ($LASTEXITCODE -ne 0) { throw 'Reference tests failed' }
Write-Host 'Read docs\TAMIL-REVIEW-32B1C.md. Disconnect networking; use an isolated ordinary-user environment without sensitive files or credentials.' -ForegroundColor Yellow
$confirm = Read-Host 'Type RUN to acknowledge the limited review and start local inference'
if ($confirm -cne 'RUN') { throw 'Inference not started' }
$out = Join-Path $work "results-32B1D-pre-$stamp"
& $py -I -B tools\indic\tamil_probe.py run "$snapshot" "$out" --reviewed-manifest 0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73 --reviewed-source-and-notices --threads 2 --repeats 2
$probeExit = $LASTEXITCODE
if (Test-Path -LiteralPath "$out\report.json") {
    Get-Content -LiteralPath "$out\report.json" -Encoding UTF8
    $result = Join-Path "$env:USERPROFILE\Downloads" "QVoice-Tamil-Results-$stamp.zip"
    Compress-Archive -Path "$out\*" -DestinationPath $result
    Write-Host "Result archive: $result"
}
if ($probeExit -ne 0) { throw 'Reference inference failed; retain output and report' }
Write-Host 'TAMIL REFERENCE SYNTHESIS COMPLETED; LISTENING REVIEW PENDING' -ForegroundColor Green
