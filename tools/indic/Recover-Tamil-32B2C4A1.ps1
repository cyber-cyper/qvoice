param([string]$Report = '')
$ErrorActionPreference = 'Stop'
$downloads = Join-Path $env:USERPROFILE 'Downloads'
if (-not $Report) { $Report = Join-Path $downloads 'QVoice-Tamil-Android-32B2C4A-20261211-213340.txt' }
$py = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1\venv\Scripts\python.exe'
$adb = 'C:\Users\Public\sdk\platform-tools\adb.exe'
$serial = 'RZ8R81PTYHV'
$exporter = Join-Path $PSScriptRoot 'export_android_wavs.py'
foreach ($p in @($Report,$py,$adb,$exporter)) { if (-not (Test-Path -LiteralPath $p -PathType Leaf)) { throw "Missing: $p" } }
if ((Get-FileHash -LiteralPath $exporter -Algorithm SHA256).Hash -ne '0f5b1e53994f20e4ab33b92dd2ead8caa243cf3db0c98102818d893b6c41cafc') { throw 'Exporter checksum mismatch' }
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$out = Join-Path $downloads "QVoice-Tamil-Android-WAVs-32B2C4A-Recovered-$stamp.zip"
$log = Join-Path $downloads "QVoice-Tamil-WAV-Recovery-$stamp.txt"
Write-Host 'Read-only recovery from the separate research package. No rebuild, reinstall or inference.'
$ErrorActionPreference = 'Continue'
try {
    & $adb devices -l
    & $py $exporter $adb $serial $Report $out 2>&1 | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
    if ($code -ne 0) { throw "Recovery failed. Upload $log. Do not bypass checksums." }
    Write-Host "RECOVERY COMPLETE: $out" -ForegroundColor Green
    Write-Host "Upload $out and $log"
} finally { $ErrorActionPreference = 'Stop' }
