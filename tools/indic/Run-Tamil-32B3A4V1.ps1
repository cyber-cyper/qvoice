param([string]$SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar', [string]$OrtAar, [string]$Bundled, [string]$serial = 'RZ8R81PTYHV')
$ErrorActionPreference = 'Stop'
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
$snapshot = Join-Path $work 'snapshot-20261211-152937'
$gradle = 'C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
$zip = Join-Path $PSScriptRoot 'QVoice-slice32B3A4V1-src.zip'
if (-not $OrtAar) { $OrtAar = Join-Path $downloads 'onnxruntime-android-1.28.2.zip' }
if (-not $Bundled) { $Bundled = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'src\main\assets\bundled' }
$aapt = Get-ChildItem -LiteralPath 'C:\Users\Public\sdk\build-tools' -Directory | Sort-Object Name -Descending | ForEach-Object { Join-Path $_.FullName 'aapt.exe' } | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
if (-not $aapt) { throw 'Android SDK aapt.exe missing; do not install unverified APK' }
foreach ($p in @($zip,$snapshot,$py,$gradle,$adb,$SherpaAar,$OrtAar,$Bundled)) { if (-not (Test-Path -LiteralPath $p)) { throw "Missing: $p" } }
$sourceHash = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'SOURCE-SHA256.txt') -TotalCount 1).Split(' ')[0]
if ($sourceHash -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sourceHash) { throw 'Source ZIP hash mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$source = Join-Path $work "source-32B3A4V-fix1-$stamp"
if (Test-Path -LiteralPath $source) { throw 'Source destination exists' }
Expand-Archive -LiteralPath $zip -DestinationPath $source
$root = Join-Path $source 'QVoice'
$script = Join-Path $root 'tools\indic\pack_abbreviation_integration.py'
if (-not (Test-Path -LiteralPath $script -PathType Leaf)) { throw 'Integration script missing' }
if (-not (Test-Path -LiteralPath (Join-Path $root 'tools/indic/pack_transfer_recoverable.py') -PathType Leaf)) { throw 'Verified transfer script missing' }
$transferScript = Join-Path $root 'tools/indic/pack_transfer_recoverable.py'
$transferReport = Join-Path $downloads "QVoice-Integration-Transfer-32B3A4V1-$stamp.json"
$stage = Join-Path $downloads "QVoice-Integration-Stage-32B3A4V1-$stamp.json"
$native = Join-Path $downloads "QVoice-Integration-APK-32B3A4V1-$stamp.json"
$manifest = Join-Path $downloads "QVoice-Integration-Manifest-32B3A4V1-$stamp.txt"
$report = Join-Path $downloads "QVoice-Integration-Comparison-32B3A4V1-$stamp.json"
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$pkg = 'com.riniso.qvoice.debug.integration'
& $py $script stage $root $SherpaAar $OrtAar $Bundled $snapshot $stage
if ($LASTEXITCODE -ne 0) { throw 'Private staging failed; upload output' }
Push-Location -LiteralPath $root
try {
    'sdk.dir=C:/Users/Public/sdk' | Set-Content local.properties -Encoding ASCII
    & $gradle :app:testDebugUnitTest :app:assembleDebug --offline --continue
    if ($LASTEXITCODE -ne 0) { throw 'Private debug build/tests failed; upload output' }
} finally { Pop-Location }
& $py $script check-apk $apk $native
if ($LASTEXITCODE -ne 0) { throw 'APK audit failed; do not install' }
$badging = @(& $aapt dump badging $apk)
if ($LASTEXITCODE -ne 0 -or -not ($badging | Where-Object { $_ -match "^package: name='com\.riniso\.qvoice\.debug\.integration' versionCode='2'" })) { throw 'Unexpected APK package/version; do not install' }
$permissions = @(& $aapt dump permissions $apk)
if ($LASTEXITCODE -ne 0 -or ($permissions -match 'android\.permission\.INTERNET')) { throw 'APK has INTERNET permission or permission inspection failed; do not install' }
@($badging + $permissions) | Set-Content -LiteralPath $manifest -Encoding UTF8
$verifiedHash = (Get-Content -LiteralPath $native -Raw | ConvertFrom-Json).apk.sha256
Write-Host 'V adds controlled abbreviation readings and two review WAVs; U long playback and all prior gates retained. It plays Tamil audio through the current audio route at 20% track gain. Set comfortable low media volume before RUN; headphones optional. All L3 recovery tools retained.'
Write-Host 'Private instrumentation-only actual QVoice debug package. No Tamil weights in APK; private local pack transferred after install, no INTERNET, no original exported app components enabled. Never distribute.'
Write-Host 'Disconnect networking on phone and PC. Only com.riniso.qvoice.debug.integration will be installed. Its private Tamil pack will be deliberately removed, corrupted, repaired and reverified. Production data is not touched.'
if ((Read-Host 'Type RUN to install and execute both private integration tests') -cne 'RUN') { throw 'Cancelled by operator' }
if ((Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash -ne $verifiedHash) { throw 'APK changed after verification' }
$logs = @(); $ErrorActionPreference = 'Continue'
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw 'ADB startup failed' }
    $devices = @(& $adb devices -l); $deviceExit = $LASTEXITCODE; $devices | Write-Host
    if ($deviceExit -ne 0 -or -not ($devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') })) { Write-Host 'Target not ready; verified installer will poll only the configured serial.' }
    $installReport = Join-Path $downloads "QVoice-Integration-Install-32B3A4V1-$stamp.json"
    & $py (Join-Path $root 'tools/indic/private_apk_install.py') $adb $serial $apk $native $installReport
    if ($LASTEXITCODE -ne 0) { throw "Private installation blocked; upload $installReport and console output" }
    $pack = Join-Path $root 'private-tamil-import.zip'
    & $py $transferScript $adb $serial $pack $stage $transferReport
    if ($LASTEXITCODE -ne 0) { throw "Private pack transfer blocked; upload $transferReport and console output" }
    foreach ($order in @('english-first','java-first')) {
        $log = Join-Path $downloads "QVoice-Integration-Runtime-32B3A4V1-$order-$stamp.txt"
        & $adb -s $serial shell am force-stop $pkg
        if ($LASTEXITCODE -ne 0) { throw 'Unable to stop private package' }
        $errLog = Join-Path $downloads "QVoice-Integration-Stderr-32B3A4V1-$order-$stamp.txt"
        $exitReport = Join-Path $downloads "QVoice-Integration-Exit-32B3A4V1-$order-$stamp.json"
        Write-Host "Starting $order with raw-byte capture"
        & $py (Join-Path $root 'tools/indic/runtime_v.py') run $root $adb $serial $order $log $errLog $exitReport
        if ($LASTEXITCODE -ne 0) { throw "Raw runtime validation failed; upload $log, $errLog, $exitReport and available reports" }
        $wavZip = Join-Path $downloads "QVoice-Integration-WAVs-32B3A4V1-$order-$stamp.zip"
        & $py $script export $adb $serial $log $wavZip
        if ($LASTEXITCODE -ne 0) { throw 'Private review WAV export failed after bounded recovery; keep device/app data, upload available reports and console diagnostics' }
        $logs += $log
    }
    & $py $script compare $logs[0] $logs[1] $report
    if ($LASTEXITCODE -ne 0) { throw 'Integration comparison failed; upload reports' }
    Write-Host 'Upload all fourteen QVoice-Integration-*32B3A4V1* files and console output.'
} finally { $ErrorActionPreference = 'Stop' }
