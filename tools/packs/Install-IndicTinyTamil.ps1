<#
  Puts the Indic Tiny Tamil voice (roadmap R4, D-063) into the QVoice DEBUG
  app on a phone connected by USB, for testing before the voice is offered
  for download (R7). Nothing leaves this PC: the model files come from the
  snapshot the Tamil research downloaded (research 32B1).

  It
    1. checks the three model files against their SHA-256 (as pinned in the
       research, revision 17681b67fe591d4594a9d2da2efe116ce49575fd);
    2. builds the pack: the three files, QVoice's indic-tiny.json and
       qvoice-voice.json (from tools\packs\indic-tiny-ta), the model's
       LICENSE.md;
    3. pushes it to the phone, checks every file's SHA-256 there, and copies
       it into the debug app's voices folder (adb run-as works only for
       debug builds, so the Play version is never touched);
    4. stops the debug app so it lists the new voice when it next starts.

  Run from the QVoice project folder:
    powershell -ExecutionPolicy Bypass -File tools\packs\Install-IndicTinyTamil.ps1
  Options: -Snapshot <folder> (default: the research's), -Adb <adb.exe>.
  (ASCII only on purpose: Windows PowerShell 5.1 reads a script without a
  byte-order mark in the system code page.)
#>
param(
    [string]$Snapshot = (Join-Path $env:USERPROFILE 'QVoice-Tamil-32B1\snapshot-20261211-152937'),
    [string]$Adb = 'C:\Users\Public\sdk\platform-tools\adb.exe',
    [string]$Package = 'com.riniso.qvoice.debug'
)
$ErrorActionPreference = 'Stop'
$voiceId = 'indic-tiny-ta'
$graphs = [ordered]@{
    'text_encoder.onnx' = '913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67'
    'flow_decoder.onnx' = '0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe'
    'vocoder.onnx'      = '44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353'
}
$packDir = Join-Path $PSScriptRoot $voiceId
$deviceDir = '/data/local/tmp/qvoice-pack'
$deviceScript = '/data/local/tmp/qvoice-install-pack.sh'

function Get-Sha256([string]$path) { (Get-FileHash -Algorithm SHA256 -LiteralPath $path).Hash.ToLowerInvariant() }

# Runs adb; stops with its output when it fails. PowerShell 5.1 turns a native
# command's stderr into errors under 'Stop', so errors are relaxed around it.
function Invoke-Adb {
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { $out = & $Adb @args 2>&1 | ForEach-Object { "$_" } } finally { $ErrorActionPreference = $old }
    if ($LASTEXITCODE -ne 0) { throw "adb $($args -join ' ') failed:`n$($out -join "`n")" }
    return $out
}

# 1. The model files
$onnx = Join-Path $Snapshot 'onnx'
if (-not (Test-Path -LiteralPath $onnx)) {
    throw "No model files at $onnx. Pass the folder of the Tamil research's snapshot with -Snapshot <folder>."
}
foreach ($name in $graphs.Keys) {
    $file = Join-Path $onnx $name
    if (-not (Test-Path -LiteralPath $file)) { throw "$name is missing from $onnx." }
    if ((Get-Sha256 $file) -ne $graphs[$name]) { throw "$name in $onnx doesn't match its pinned SHA-256; nothing was changed." }
}
Write-Host 'Model files: checked'

# 2. The pack
$stage = Join-Path ([IO.Path]::GetTempPath()) "qvoice-$voiceId"
if (Test-Path -LiteralPath $stage) { Remove-Item -Recurse -Force -LiteralPath $stage }
New-Item -ItemType Directory -Path $stage | Out-Null
try {
    foreach ($name in $graphs.Keys) { Copy-Item -LiteralPath (Join-Path $onnx $name) -Destination $stage }
    Copy-Item -LiteralPath (Join-Path $packDir 'indic-tiny.json') -Destination $stage
    Copy-Item -LiteralPath (Join-Path $packDir 'qvoice-voice.json') -Destination $stage
    $license = Join-Path $Snapshot 'LICENSE.md'
    if (Test-Path -LiteralPath $license) { Copy-Item -LiteralPath $license -Destination $stage }
    $expected = @{}
    Get-ChildItem -LiteralPath $stage -File | ForEach-Object { $expected[$_.Name] = Get-Sha256 $_.FullName }

    # 3. To the phone
    $devices = Invoke-Adb devices | Where-Object { $_ -match "`tdevice$" }
    if (@($devices).Count -ne 1) { throw "Connect exactly one phone with USB debugging on (adb sees $(@($devices).Count))." }
    $installed = Invoke-Adb shell pm list packages $Package
    if (-not ($installed -contains "package:$Package")) { throw "$Package isn't installed. Build and install the debug app first (docs/TESTING.md)." }
    Invoke-Adb shell am force-stop $Package | Out-Null
    Invoke-Adb shell rm -rf $deviceDir | Out-Null
    Write-Host 'Pushing the pack (91 MB)...'
    Invoke-Adb push $stage $deviceDir | Out-Null
    foreach ($name in $expected.Keys) {
        $line = (Invoke-Adb shell sha256sum "$deviceDir/$name") -join ''
        if (-not $line.StartsWith($expected[$name])) { throw "$name arrived damaged on the phone (USB?). Run this again." }
    }
    Write-Host 'On the phone: every file checked'
    Invoke-Adb push (Join-Path $PSScriptRoot 'device-install-pack.sh') $deviceScript | Out-Null
    Invoke-Adb shell run-as $Package sh $deviceScript $Package $voiceId | ForEach-Object { Write-Host $_ }
    Invoke-Adb shell am force-stop $Package | Out-Null
    Invoke-Adb shell rm -rf $deviceDir $deviceScript | Out-Null
    Write-Host "Indic Tiny Tamil is in QVoice debug. Open QVoice debug: Voices lists it under 'On this phone'." -ForegroundColor Green
} finally {
    Remove-Item -Recurse -Force -LiteralPath $stage -ErrorAction SilentlyContinue
}
