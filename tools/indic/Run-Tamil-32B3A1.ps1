param(
    [string]$SherpaAar,
    [string]$OrtAar,
    [string]$ProductionApk,
    [string]$ProbeApk
)
$ErrorActionPreference = 'Stop'
# Read-only: no Gradle build, installs, network, model reads or device operations.
$work = Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1'
$py = Join-Path $work 'venv\Scripts\python.exe'
if (-not (Test-Path -LiteralPath $py -PathType Leaf)) { throw "Existing Python venv missing: $py" }
if (-not $SherpaAar) {
    $SherpaAar = 'C:\Users\Public\QVoice-slice02-fix1-src\QVoice\app\libs\sherpa-onnx-1.13.8.aar'
    if (-not (Test-Path -LiteralPath $SherpaAar -PathType Leaf)) {
        $matches = @(Get-ChildItem -LiteralPath 'C:\Users\Public' -Directory -Filter 'QVoice*' | ForEach-Object {
            foreach ($rel in @('QVoice\app\libs\sherpa-onnx-1.13.8.aar','app\libs\sherpa-onnx-1.13.8.aar')) {
                $candidate = Join-Path $_.FullName $rel
                if (Test-Path -LiteralPath $candidate -PathType Leaf) { Get-Item -LiteralPath $candidate }
            }
        } | Where-Object { (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash -eq '633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96' } | Sort-Object LastWriteTime -Descending)
        if ($matches.Count -eq 0) { throw 'Pinned sherpa AAR not found. Rerun with -SherpaAar and the full path of your original QVoice app/libs AAR.' }
        $SherpaAar = $matches[0].FullName
    }
}
if (-not $OrtAar) {
    $gradleHome = $env:GRADLE_USER_HOME
    if (-not $gradleHome) { $gradleHome = Join-Path $env:USERPROFILE '.gradle' }
    $coordinate = Join-Path $gradleHome 'caches\modules-2\files-2.1\com.microsoft.onnxruntime\onnxruntime-android\1.23.2'
    if (-not (Test-Path -LiteralPath $coordinate -PathType Container)) { throw 'Exact ORT Gradle cache coordinate missing. Rerun with -OrtAar and the full path to the 1.23.2 AAR.' }
    $matches = @(Get-ChildItem -LiteralPath $coordinate -Recurse -File -Filter 'onnxruntime-android-1.23.2.aar')
    if ($matches.Count -eq 0) { throw 'ORT 1.23.2 AAR not found. Use -OrtAar.' }
    $hashes = @($matches | ForEach-Object { (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash } | Select-Object -Unique)
    if ($hashes.Count -ne 1) { throw 'Different ORT cache binaries found; choose reviewed AAR explicitly with -OrtAar.' }
    $OrtAar = $matches[0].FullName
}
foreach ($p in @($SherpaAar,$OrtAar)) { if (-not (Test-Path -LiteralPath $p -PathType Leaf)) { throw "Required AAR missing: $p" } }
if (-not $ProductionApk) {
    $p = Join-Path (Split-Path -Parent (Split-Path -Parent $SherpaAar)) 'build\outputs\apk\debug\app-debug.apk'
    if (Test-Path -LiteralPath $p -PathType Leaf) { $ProductionApk = $p }
}
if (-not $ProbeApk -and (Test-Path -LiteralPath $work)) {
    $recent = @(Get-ChildItem -LiteralPath $work -Directory -Filter 'source-32B2C4C*' | ForEach-Object {
        $p = Join-Path $_.FullName 'QVoice\tools\indic\android-probe\app\build\outputs\apk\debug\app-debug.apk'
        if (Test-Path -LiteralPath $p -PathType Leaf) { Get-Item -LiteralPath $p }
    } | Sort-Object LastWriteTime -Descending)
    if ($recent.Count -gt 0) { $ProbeApk = $recent[0].FullName }
}
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$output = Join-Path (Join-Path $env:USERPROFILE 'Downloads') "QVoice-Native-Inventory-32B3A1-$stamp.json"
$argsList = @('--sherpa',$SherpaAar,'--ort',$OrtAar,'--output',$output)
if ($ProductionApk) { $argsList += @('--production-apk',$ProductionApk) } else { Write-Warning 'Production APK unavailable; AAR inventory will still run.' }
if ($ProbeApk) { $argsList += @('--probe-apk',$ProbeApk) } else { Write-Warning 'Research APK unavailable; AAR inventory will still run.' }
Write-Host "Sherpa: $SherpaAar"
Write-Host "ORT: $OrtAar"
if ($ProductionApk) { Write-Host "Production APK: $ProductionApk" }
if ($ProbeApk) { Write-Host "Research APK: $ProbeApk" }
& $py (Join-Path $PSScriptRoot 'native_inventory.py') @argsList
if ($LASTEXITCODE -ne 0) { throw 'Native inventory failed; send the error output. No binaries were changed.' }
Write-Host "Upload $output" -ForegroundColor Green
