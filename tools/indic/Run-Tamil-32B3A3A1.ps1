param([string]$SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar', [string]$OrtAar, [string]$Bundled)
$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$snapshot = Join-Path $work 'snapshot-20261211-152937'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$serial = 'RZ8R81PTYHV'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Join-Path $PSScriptRoot 'QVoice-slice32B3A3A1-src.zip'
$parity = Join-Path $PSScriptRoot 'QVoice-Tamil-Parity-20261211-190554.zip'
if (-not $OrtAar) { $OrtAar = Join-Path $downloads 'onnxruntime-android-1.28.2.zip' }
if (-not (Test-Path -LiteralPath $OrtAar -PathType Leaf)) { throw 'Download onnxruntime-android-1.28.2.zip from https://github.com/csukuangfj/onnxruntime-libs/releases/tag/v1.28.2 first. Do not extract it.' }
if ((Get-FileHash -LiteralPath $OrtAar -Algorithm SHA256).Hash -ne '01518867f78241138b6aa25925802e843a4fa9085af8d303d49e35bbb52aff4d') { throw 'Upstream release archive SHA-256 mismatch; do not use it.' }
if (-not $Bundled) { $Bundled = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'src\main\assets\bundled' }
foreach ($p in @($zip,$parity,$py,$snapshot,$gradle,$adb,$SherpaAar,$OrtAar,$Bundled)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$sourceHash = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'SOURCE-SHA256.txt') -TotalCount 1).Split(' ')[0]
if ($sourceHash -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sourceHash) { throw 'Source ZIP hash mismatch' }
if ((Get-FileHash -LiteralPath $parity -Algorithm SHA256).Hash -ne '5b5cd4d2c795bbddd467f671a3000a11a092b5a4280b9e2398f0612b69ac911c') { throw 'Parity archive mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B3A3A1-$stamp"
if (Test-Path -LiteralPath $source) { throw "Source destination exists: $source" }
Expand-Archive -LiteralPath $zip -DestinationPath $source
Set-Location "$source\QVoice"
$indic = Join-Path (Get-Location).Path 'tools/indic'
$matchedScript = Join-Path $indic 'matched_runtime.py'
$stageScript = Join-Path $indic 'stage_android_probe.py'
$regressionScript = Join-Path $indic 'regression_runtime.py'
$exportScript = Join-Path $indic 'export_android_wavs.py'
foreach ($scriptPath in @($matchedScript,$stageScript,$regressionScript,$exportScript)) {
    if (-not (Test-Path -LiteralPath $scriptPath -PathType Leaf)) { throw "Missing Python script: $scriptPath" }
}
Write-Host 'Verified all four Python script paths.'
$symbols = Join-Path $downloads "QVoice-Shared-Symbols-32B3A3A1-$stamp.json"
& $py $matchedScript inspect $SherpaAar $OrtAar $symbols
$symbolExit = $LASTEXITCODE
if ($symbolExit -eq 3) { Write-Host "Static symbol incompatibility: matched candidate not built. Upload $symbols" -ForegroundColor Yellow; return }
if ($symbolExit -ne 0) { throw "Symbol inspection failed; send output. Do not bypass verification." }
& $py $stageScript $snapshot $parity
if ($LASTEXITCODE -ne 0) { throw 'Tamil input staging failed' }
& $py $regressionScript prepare $SherpaAar $OrtAar $Bundled
if ($LASTEXITCODE -ne 0) { throw 'Shared candidate staging failed; send output. Do not bypass verification.' }
Set-Location tools\indic\android-probe
'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
& $gradle assembleDebug --offline --continue
if ($LASTEXITCODE -ne 0) { throw 'Candidate build failed; send output' }
$apk = Join-Path (Get-Location).Path 'app\build\outputs\apk\debug\app-debug.apk'
$native = Join-Path $downloads "QVoice-Shared-APK-Inventory-32B3A3A1-$stamp.json"
& $py $matchedScript check-apk $SherpaAar $OrtAar $apk $native
if ($LASTEXITCODE -ne 0) { throw 'Candidate APK hash audit failed; do not install' }
Write-Host 'PRIVATE experimental APK contains local English and Tamil weights. Never distribute or upload to Play.' -ForegroundColor Yellow
Write-Host 'Disconnect networking on phone and PC. Only com.riniso.qvoice.indicprobe.regression will be installed.'
if ((Read-Host 'Type RUN to install and execute the private shared-runtime test') -cne 'RUN') { throw 'Cancelled by operator' }
$logs = @()
$exports = @()
$ErrorActionPreference = 'Continue'
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw 'ADB startup failed' }
    $devices = @(& $adb devices -l); $deviceExit = $LASTEXITCODE
    $devices | Write-Host
    if ($deviceExit -ne 0 -or -not ($devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') })) { throw 'Target phone unavailable' }
    & $adb -s $serial install --no-streaming -r $apk
    if ($LASTEXITCODE -ne 0) { throw 'Candidate installation failed' }
    foreach ($order in @('english-first','tamil-first')) {
        $log = Join-Path $downloads "QVoice-Shared-Runtime-32B3A3A1-$order-$stamp.txt"
        $wav = Join-Path $downloads "QVoice-Shared-WAVs-32B3A3A1-$order-$stamp.zip"
        & $adb -s $serial shell am force-stop com.riniso.qvoice.indicprobe.regression
        if ($LASTEXITCODE -ne 0) { throw 'Unable to stop private regression package' }
        & $adb -s $serial shell am instrument -w -e order $order com.riniso.qvoice.indicprobe.regression/com.riniso.qvoice.indicprobe.ProbeInstrumentation 2>&1 | Tee-Object -FilePath $log
        $instrumentExit = $LASTEXITCODE
        if ($instrumentExit -ne 0 -or -not (Select-String -LiteralPath $log -Pattern '^QVOICE_INDIC_PROBE_COMPLETED$' -Quiet)) { throw "Candidate failed or incomplete. Upload $log, $native and $symbols. Do not modify production." }
        $logs += $log
        & $py $exportScript $adb $serial $log $wav --package com.riniso.qvoice.indicprobe.regression
        if ($LASTEXITCODE -ne 0) { Write-Warning "WAV collection failed for $order; upload console and report. Continuing inference tests." } else { $exports += $wav }
    }
    $comparison = Join-Path $downloads "QVoice-Shared-Regression-32B3A3A1-$stamp.json"
    & $py $regressionScript compare $logs[0] $logs[1] $comparison
    $gateExit = $LASTEXITCODE
    Write-Host "Upload $comparison, $native, $symbols, $logs and $exports"
    if ($gateExit -ne 0) { throw 'Regression gate blocked; upload reports. Do not modify production.' }
    Write-Host 'Order tests completed; review flags are not production approval.'
} finally { $ErrorActionPreference = 'Stop' }
