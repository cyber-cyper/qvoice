$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$snapshot = Join-Path $work 'snapshot-20261211-152937'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$serial = 'RZ8R81PTYHV'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Get-ChildItem -LiteralPath $downloads -File | Where-Object { $_.Name -match '^QVoice-slice32B2C4A1-src( \(\d+\))?\.zip$' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$parity = Get-ChildItem -LiteralPath $downloads -File | Where-Object { $_.Name -match '^QVoice-Tamil-Parity-20261211-190554( \(\d+\))?\.zip$' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $zip -or -not $parity) { throw 'Download 32B2C4A1 source and retain the original parity ZIP in Downloads.' }
foreach ($p in @($py,$snapshot,$gradle,$adb)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B2C4A1-$stamp"
Expand-Archive -LiteralPath $zip.FullName -DestinationPath $source
Set-Location "$source\QVoice"
& $py tools\indic\stage_android_probe.py $snapshot $parity.FullName
if ($LASTEXITCODE -ne 0) { throw 'Input staging failed; do not bypass hashes.' }
Set-Location tools\indic\android-probe
'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
& $gradle assembleDebug --continue
if ($LASTEXITCODE -ne 0) { throw 'Research APK build failed' }
$apk = Join-Path (Get-Location).Path 'app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path -LiteralPath $apk)) { throw 'Research APK missing' }
Write-Host 'Research APK includes local model weights and captured tensors. Do not distribute or upload to Play.' -ForegroundColor Yellow
Write-Host 'Disconnect networking on phone and PC after dependencies are fetched. Only the separate research package is installed.'
if ((Read-Host 'Type RUN to install and execute the private test APK') -cne 'RUN') { throw 'Cancelled by operator' }
$log = Join-Path $downloads "QVoice-Tamil-Android-32B2C4A1-$stamp.txt"
$ErrorActionPreference = 'Continue'
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw 'ADB startup failed' }
    $devices = @(& $adb devices -l); $deviceExit = $LASTEXITCODE
    $devices | Write-Host
    if ($deviceExit -ne 0 -or -not ($devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') })) { throw 'Target phone unavailable' }
    & $adb -s $serial install --no-streaming -r $apk
    if ($LASTEXITCODE -ne 0) { throw 'Research APK installation failed' }
    & $adb -s $serial shell am instrument -w com.riniso.qvoice.indicprobe/.ProbeInstrumentation 2>&1 | Tee-Object -FilePath $log
    $instrumentExit = $LASTEXITCODE
    if ($instrumentExit -ne 0 -or -not (Select-String -LiteralPath $log -Pattern '^QVOICE_INDIC_PROBE_COMPLETED$' -Quiet)) { throw "Probe failed or incomplete; send $log" }
    $results = Join-Path $downloads "QVoice-Tamil-Android-WAVs-32B2C4A1-$stamp.zip"
    $exporter = Join-Path $source 'QVoice\tools\indic\export_android_wavs.py'
    & $py $exporter $adb $serial $log $results
    if ($LASTEXITCODE -ne 0) { throw "WAV collection failed; send $log" }
    Write-Host "ANDROID PROBE COMPLETED. Report: $log; WAVs: $results" -ForegroundColor Green
    & $adb -s $serial shell am start -n com.riniso.qvoice.indicprobe/.TamilResearchActivity
    if ($LASTEXITCODE -ne 0) { Write-Warning 'Open QVoice Tamil Research Probe manually.' }
} finally { $ErrorActionPreference = 'Stop' }
