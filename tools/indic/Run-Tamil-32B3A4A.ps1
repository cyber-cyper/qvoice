param([string]$SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar', [string]$OrtAar, [string]$Bundled)
$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Join-Path $PSScriptRoot 'QVoice-slice32B3A4A-src.zip'
if (-not $OrtAar) { $OrtAar = Join-Path $downloads 'onnxruntime-android-1.28.2.zip' }
if (-not $Bundled) { $Bundled = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'src\main\assets\bundled' }
foreach ($p in @($zip,$py,$gradle,$SherpaAar,$OrtAar,$Bundled)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$sourceHash = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'SOURCE-SHA256.txt') -TotalCount 1).Split(' ')[0]
if ($sourceHash -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sourceHash) { throw 'Source ZIP hash mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B3A4A-$stamp"
if (Test-Path -LiteralPath $source) { throw 'Source destination exists' }
Expand-Archive -LiteralPath $zip -DestinationPath $source
$root = Join-Path $source 'QVoice'
$script = Join-Path $root 'tools\indic\production_runtime_packaging.py'
if (-not (Test-Path -LiteralPath $script -PathType Leaf)) { throw 'Packaging script missing' }
$gate = Join-Path $downloads "QVoice-Packaging-Gate-32B3A4A-$stamp.json"
$stage = Join-Path $downloads "QVoice-Packaging-Stage-32B3A4A-$stamp.json"
$report = Join-Path $downloads "QVoice-Packaging-Comparison-32B3A4A-$stamp.json"
$baseline = Join-Path $source 'baseline-private-debug.apk'
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
Write-Host 'Private debug packaging only. No device connection or installation. Never distribute either APK.'
& $py $script baseline $SherpaAar $OrtAar $root $Bundled $gate
if ($LASTEXITCODE -ne 0) { throw 'Baseline staging failed; upload output' }
Push-Location -LiteralPath $root
try {
    'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
    & $gradle :app:testDebugUnitTest :app:assembleDebug --offline --continue
    if ($LASTEXITCODE -ne 0) { throw 'Baseline debug build/tests failed; upload output' }
    Copy-Item -LiteralPath $apk -Destination $baseline
    & $py $script candidate $SherpaAar $OrtAar $root $stage
    if ($LASTEXITCODE -ne 0) { throw 'Candidate staging failed; upload output' }
    & $gradle :app:testDebugUnitTest :app:assembleDebug --offline --continue
    if ($LASTEXITCODE -ne 0) { throw 'Candidate debug build/tests failed; upload output' }
    & $py $script compare $SherpaAar $OrtAar $baseline $apk $report
    if ($LASTEXITCODE -ne 0) { throw 'APK comparison failed; upload output. Do not install.' }
    Write-Host 'Upload the three QVoice-Packaging-*32B3A4A*.json reports and full console output. Do not upload APKs.'
} finally { Pop-Location }
