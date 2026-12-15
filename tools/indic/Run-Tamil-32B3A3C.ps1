param([string]$SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar', [string]$OrtAar, [string]$Bundled)
$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$serial = 'RZ8R81PTYHV'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Join-Path $PSScriptRoot 'QVoice-slice32B3A3C-src.zip'
if (-not $OrtAar) { $OrtAar = Join-Path $downloads 'onnxruntime-android-1.28.2.zip' }
if (-not $Bundled) { $Bundled = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'src\main\assets\bundled' }
foreach ($p in @($zip,$py,$gradle,$adb,$SherpaAar,$OrtAar,$Bundled)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$sourceHash = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'SOURCE-SHA256.txt') -TotalCount 1).Split(' ')[0]
if ($sourceHash -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sourceHash) { throw 'Source ZIP hash mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B3A3C-$stamp"
if (Test-Path -LiteralPath $source) { throw 'Source destination exists' }
Expand-Archive -LiteralPath $zip -DestinationPath $source
$indic = Join-Path $source 'QVoice\tools\indic'
$script = Join-Path $indic 'english_control.py'
if (-not (Test-Path -LiteralPath $script -PathType Leaf)) { throw 'Control script missing' }
$apks = @{}; $packages = @{'sherpa-only'='com.riniso.qvoice.indicprobe.controlsherpa'; 'java-initialized'='com.riniso.qvoice.indicprobe.controljava'}
foreach ($mode in @('sherpa-only','java-initialized')) {
    $dest = Join-Path $source "control-$mode"
    & $py $script prepare $SherpaAar $OrtAar $Bundled $dest $mode
    if ($LASTEXITCODE -ne 0) { throw 'Control staging failed' }
    Set-Location -LiteralPath $dest
    'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
    & $gradle assembleDebug --offline --continue
    if ($LASTEXITCODE -ne 0) { throw 'Control build failed' }
    $apk = Join-Path $dest 'app\build\outputs\apk\debug\app-debug.apk'
    $native = Join-Path $downloads "QVoice-English-Control-APK-32B3A3C-$mode-$stamp.json"
    & $py $script check-apk $SherpaAar $OrtAar $apk $mode $native
    if ($LASTEXITCODE -ne 0) { throw 'Control APK audit failed; do not install' }
    $apks[$mode] = $apk
}
Write-Host 'Private English-only APKs contain local Kitten weights. Do not distribute. No Tamil weights or production changes.'
Write-Host 'Disconnect networking on phone and PC. Only the two private control packages will be installed.'
if ((Read-Host 'Type RUN to execute four private English control processes') -cne 'RUN') { throw 'Cancelled by operator' }
$logs = @(); $ErrorActionPreference = 'Continue'
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw 'ADB startup failed' }
    $devices = @(& $adb devices -l); $deviceExit = $LASTEXITCODE; $devices | Write-Host
    if ($deviceExit -ne 0 -or -not ($devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') })) { throw 'Target phone unavailable' }
    foreach ($mode in @('sherpa-only','java-initialized')) {
        & $adb -s $serial install --no-streaming -r $apks[$mode]
        if ($LASTEXITCODE -ne 0) { throw 'Control installation failed' }
    }
    # Alternate conditions to reduce simple order/thermal confounding.
    foreach ($round in @(1,2)) {
        foreach ($mode in @('sherpa-only','java-initialized')) {
            $pkg = $packages[$mode]
            $log = Join-Path $downloads "QVoice-English-Control-32B3A3C-$mode-$round-$stamp.txt"
            $wav = Join-Path $downloads "QVoice-English-WAVs-32B3A3C-$mode-$round-$stamp.zip"
            & $adb -s $serial shell am force-stop $pkg
            if ($LASTEXITCODE -ne 0) { throw 'Unable to stop private control' }
            & $adb -s $serial shell am instrument -w "$pkg/com.riniso.qvoice.indicprobe.EnglishControlInstrumentation" 2>&1 | Tee-Object -FilePath $log
            $code = $LASTEXITCODE
            if ($code -ne 0 -or -not (Select-String -LiteralPath $log -Pattern '^QVOICE_INDIC_PROBE_COMPLETED$' -Quiet)) { throw "Control failed: upload $log and available reports" }
            $logs += $log
            & $py $script export $adb $serial $log $wav
            if ($LASTEXITCODE -ne 0) { throw "WAV export failed: upload $log; do not overwrite recordings" }
        }
    }
    $comparison = Join-Path $downloads "QVoice-English-Control-Comparison-32B3A3C-$stamp.json"
    & $py $script compare $comparison @logs
    if ($LASTEXITCODE -ne 0) { throw 'Control comparison failed; upload reports' }
    Write-Host 'Upload all QVoice-English-*32B3A3C* reports and WAV ZIPs from this run.'
} finally { $ErrorActionPreference = 'Stop' }
