<#
  Puts Indic Tiny voices (roadmap L1, D-063, D-068) into the QVoice DEBUG app
  on a phone connected by USB, for testing before they are offered for
  download (L2).

  For each language it
    1. downloads the three model files and the model's LICENSE.md from the
       publisher's Hugging Face repo at the revision pinned in
       tools\packs\indic-tiny-<code>\pins.json, into a cache on this PC
       (the 54 MB vocoder is the same file for every language: downloaded
       once), and checks every file's SHA-256 against the pin;
    2. builds the pack: those files plus QVoice's indic-tiny.json and
       qvoice-voice.json from tools\packs\indic-tiny-<code>;
    3. pushes it to the phone, checks every file's SHA-256 there, and copies
       it into the debug app's voices folder (adb run-as works only for
       debug builds, so the Play version is never touched).
  Then it stops the debug app so it lists the new voices when it next starts.

  Run from the QVoice project folder, e.g.:
    powershell -ExecutionPolicy Bypass -File tools\packs\Install-IndicTiny.ps1 -Languages hi,bn
  Languages: hi bn mr te gu kn or ml pa as (each pack takes about 91 MB on
  the phone). Options: -Cache <folder>, -Adb <adb.exe>.
  (ASCII only on purpose: Windows PowerShell 5.1 reads a script without a
  byte-order mark in the system code page.)
#>
param(
    [Parameter(Mandatory = $true)][string[]]$Languages,
    [string]$Cache = 'C:\Users\Public\QVoice-binaries\indic-tiny',
    [string]$Adb = 'C:\Users\Public\sdk\platform-tools\adb.exe',
    [string]$Package = 'com.riniso.qvoice.debug'
)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
$deviceDir = '/data/local/tmp/qvoice-pack'
$deviceScript = '/data/local/tmp/qvoice-install-pack.sh'
$packFiles = [ordered]@{
    'onnx/text_encoder.onnx' = 'text_encoder.onnx'
    'onnx/flow_decoder.onnx' = 'flow_decoder.onnx'
    'onnx/vocoder.onnx'      = 'vocoder.onnx'
    'LICENSE.md'             = 'LICENSE.md'
}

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

# A file in the cache, named by its SHA-256: downloaded once, checked every time.
function Get-PinnedFile([string]$repo, [string]$revision, [string]$path, [string]$sha) {
    $file = Join-Path $Cache "$sha$([IO.Path]::GetExtension($path))"
    if ((Test-Path -LiteralPath $file) -and ((Get-Sha256 $file) -eq $sha)) { return $file }
    $part = "$file.part"
    Write-Host "  downloading $path ..."
    Invoke-WebRequest -UseBasicParsing "https://huggingface.co/$repo/resolve/$revision/$path" -OutFile $part
    if ((Get-Sha256 $part) -ne $sha) {
        Remove-Item -Force -LiteralPath $part
        throw "$repo $path doesn't match its pinned SHA-256; nothing was installed."
    }
    Move-Item -Force -LiteralPath $part -Destination $file
    return $file
}

$Languages = @($Languages | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim().ToLowerInvariant() } | Where-Object { $_ })
foreach ($code in $Languages) {
    if (-not (Test-Path -LiteralPath (Join-Path $PSScriptRoot "indic-tiny-$code\pins.json"))) {
        throw "No pack description for '$code'. Choose from: hi bn mr te gu kn or ml pa as."
    }
}
New-Item -ItemType Directory -Force -Path $Cache | Out-Null

# The phone, before downloading anything.
$devices = Invoke-Adb devices | Where-Object { $_ -match "`tdevice$" }
if (@($devices).Count -ne 1) { throw "Connect exactly one phone with USB debugging on (adb sees $(@($devices).Count))." }
$installed = Invoke-Adb shell pm list packages $Package
if (-not ($installed -contains "package:$Package")) { throw "$Package isn't installed. Build and install the debug app first (docs/TESTING.md)." }
Invoke-Adb push (Join-Path $PSScriptRoot 'device-install-pack.sh') $deviceScript | Out-Null

foreach ($code in $Languages) {
    $packDir = Join-Path $PSScriptRoot "indic-tiny-$code"
    $pins = Get-Content -Raw -Encoding UTF8 -LiteralPath (Join-Path $packDir 'pins.json') | ConvertFrom-Json
    $voiceId = "indic-tiny-$code"
    Write-Host "$voiceId ($($pins.repo) at $($pins.revision.Substring(0, 8)))"

    # 1. The model files
    $sources = [ordered]@{}
    foreach ($path in $packFiles.Keys) {
        $sources[$packFiles[$path]] = Get-PinnedFile $pins.repo $pins.revision $path $pins.files.$path
    }

    # 2. The pack
    $stage = Join-Path ([IO.Path]::GetTempPath()) "qvoice-$voiceId"
    if (Test-Path -LiteralPath $stage) { Remove-Item -Recurse -Force -LiteralPath $stage }
    New-Item -ItemType Directory -Path $stage | Out-Null
    try {
        foreach ($name in $sources.Keys) { Copy-Item -LiteralPath $sources[$name] -Destination (Join-Path $stage $name) }
        Copy-Item -LiteralPath (Join-Path $packDir 'indic-tiny.json') -Destination $stage
        Copy-Item -LiteralPath (Join-Path $packDir 'qvoice-voice.json') -Destination $stage
        $expected = @{}
        Get-ChildItem -LiteralPath $stage -File | ForEach-Object { $expected[$_.Name] = Get-Sha256 $_.FullName }

        # 3. To the phone
        Invoke-Adb shell am force-stop $Package | Out-Null
        Invoke-Adb shell rm -rf $deviceDir | Out-Null
        Write-Host '  pushing the pack (91 MB)...'
        Invoke-Adb push $stage $deviceDir | Out-Null
        foreach ($name in $expected.Keys) {
            $line = (Invoke-Adb shell sha256sum "$deviceDir/$name") -join ''
            if (-not $line.StartsWith($expected[$name])) { throw "$name arrived damaged on the phone (USB?). Run this again." }
        }
        Invoke-Adb shell run-as $Package sh $deviceScript $Package $voiceId | Out-Null
        Invoke-Adb shell rm -rf $deviceDir | Out-Null
        Write-Host "  installed and checked" -ForegroundColor Green
    } finally {
        Remove-Item -Recurse -Force -LiteralPath $stage -ErrorAction SilentlyContinue
    }
}
Invoke-Adb shell am force-stop $Package | Out-Null
Invoke-Adb shell rm -f $deviceScript | Out-Null
Write-Host "Done. Open QVoice debug: Voices lists them under 'On this phone'." -ForegroundColor Green
