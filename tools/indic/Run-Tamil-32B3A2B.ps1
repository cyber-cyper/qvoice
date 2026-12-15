param([string]$SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar', [string]$OrtAar, [string]$Bundled)
$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$snapshot = Join-Path $work 'snapshot-20261211-152937'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$serial = 'RZ8R81PTYHV'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Join-Path $PSScriptRoot 'QVoice-slice32B3A2B-src.zip'
$parity = Join-Path $PSScriptRoot 'QVoice-Tamil-Parity-20261211-190554.zip'
if (-not $OrtAar) {
    $g = $env:GRADLE_USER_HOME
    if (-not $g) { $g = Join-Path $env:USERPROFILE '.gradle' }
    $coord = Join-Path $g 'caches\modules-2\files-2.1\com.microsoft.onnxruntime\onnxruntime-android\1.23.2'
    $matches = @(Get-ChildItem -LiteralPath $coord -Recurse -File -Filter 'onnxruntime-android-1.23.2.aar' | Where-Object { (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash -eq '82048d1f462218adae4ba76477089ab0ba76093d84f733540066db1a8ba6b827' })
    if ($matches.Count -lt 1) { throw 'Original inventoried ORT AAR not found; supply -OrtAar.' }
    $OrtAar = $matches[0].FullName
}
if (-not $Bundled) { $Bundled = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'src\main\assets\bundled' }
foreach ($p in @($zip,$parity,$py,$snapshot,$gradle,$adb,$SherpaAar,$OrtAar,$Bundled)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$sourceHash = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'SOURCE-SHA256.txt') -TotalCount 1).Split(' ')[0]
if ($sourceHash -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sourceHash) { throw 'Source ZIP hash mismatch' }
if ((Get-FileHash -LiteralPath $parity -Algorithm SHA256).Hash -ne '5b5cd4d2c795bbddd467f671a3000a11a092b5a4280b9e2398f0612b69ac911c') { throw 'Parity archive mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B3A2B-$stamp"
if (Test-Path -LiteralPath $source) { throw "Source destination exists: $source" }
Expand-Archive -LiteralPath $zip -DestinationPath $source
Set-Location "$source\QVoice"
$symbols = Join-Path $downloads "QVoice-Shared-Symbols-32B3A2B-$stamp.json"
& $py tools\indic\prepare_shared_runtime.py symbol-report $SherpaAar $OrtAar $symbols
$symbolExit = $LASTEXITCODE
if ($symbolExit -eq 3) { Write-Host "Static symbol incompatibility: reverse candidate not built. Upload $symbols" -ForegroundColor Yellow; return }
if ($symbolExit -ne 0) { throw "Symbol inspection failed; send output. Do not bypass verification." }
& $py tools\indic\stage_android_probe.py $snapshot $parity
if ($LASTEXITCODE -ne 0) { throw 'Tamil input staging failed' }
& $py tools\indic\prepare_shared_runtime.py prepare $SherpaAar $OrtAar $Bundled --reverse
if ($LASTEXITCODE -ne 0) { throw 'Shared candidate staging failed; send output. Do not bypass verification.' }
Set-Location tools\indic\android-probe
'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
& $gradle assembleDebug --offline --continue
if ($LASTEXITCODE -ne 0) { throw 'Candidate build failed; send output' }
$apk = Join-Path (Get-Location).Path 'app\build\outputs\apk\debug\app-debug.apk'
$native = Join-Path $downloads "QVoice-Shared-APK-Inventory-32B3A2B-$stamp.json"
& $py (Join-Path $source 'QVoice\tools\indic\prepare_shared_runtime.py') check-apk $apk $native --reverse
if ($LASTEXITCODE -ne 0) { throw 'Candidate APK hash audit failed; do not install' }
Write-Host 'PRIVATE experimental APK contains local English and Tamil weights. Never distribute or upload to Play.' -ForegroundColor Yellow
Write-Host 'Disconnect networking on phone and PC. Only com.riniso.qvoice.indicprobe.reverse will be installed.'
if ((Read-Host 'Type RUN to install and execute the private shared-runtime test') -cne 'RUN') { throw 'Cancelled by operator' }
$log = Join-Path $downloads "QVoice-Shared-Runtime-32B3A2B-$stamp.txt"
$ErrorActionPreference = 'Continue'
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw 'ADB startup failed' }
    $devices = @(& $adb devices -l); $deviceExit = $LASTEXITCODE
    $devices | Write-Host
    if ($deviceExit -ne 0 -or -not ($devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') })) { throw 'Target phone unavailable' }
    & $adb -s $serial install --no-streaming -r $apk
    if ($LASTEXITCODE -ne 0) { throw 'Candidate installation failed' }
    & $adb -s $serial shell am instrument -w com.riniso.qvoice.indicprobe.reverse/com.riniso.qvoice.indicprobe.ProbeInstrumentation 2>&1 | Tee-Object -FilePath $log
    $instrumentExit = $LASTEXITCODE
    if ($instrumentExit -ne 0 -or -not (Select-String -LiteralPath $log -Pattern '^QVOICE_INDIC_PROBE_COMPLETED$' -Quiet)) { throw "Candidate failed or incomplete. Upload $log, $native and $symbols. Do not modify production." }
    Write-Host "Candidate completed; compatibility review pending. Upload $log, $native and $symbols" -ForegroundColor Green
} finally { $ErrorActionPreference = 'Stop' }
