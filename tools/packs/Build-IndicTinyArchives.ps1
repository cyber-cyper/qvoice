<#
  Packs the Indic Tiny voices (roadmap L2, D-069) for QVoice's own GitHub
  release, from which the app will download them like any other voice.

  For each language it takes the model files from the cache (downloading any
  that are missing from the publisher's Hugging Face repo at the pinned
  revision), checks every one against tools\packs\indic-tiny-<code>\pins.json,
  and writes indic-tiny-<code>.tar.bz2 with one folder, indic-tiny-<code>,
  holding:
    text_encoder.onnx, flow_decoder.onnx, vocoder.onnx  the publisher's model
    indic-tiny.json                                     QVoice's description of it
    LICENSE.md                                          the publisher's licence text
  Then it opens each archive again with tar and checks the file list, and
  writes SHA256SUMS.txt beside them.

  Run from the QVoice project folder:
    powershell -ExecutionPolicy Bypass -File tools\packs\Build-IndicTinyArchives.ps1
  Options: -Languages hi,bn (default: all twelve), -Out <folder> (default:
  Downloads\qvoice-voices-1), -Cache <folder>.
  Tamil (release voices-2, slice 53):
    ... Build-IndicTinyArchives.ps1 -Languages ta -Out $env:USERPROFILE\Downloads\qvoice-voices-2
  Indian English (release voices-3, slice 56): the same with -Languages en and qvoice-voices-3.
  Uses Windows' own tar.exe (Windows 10 1803 and later), which writes bzip2.
  (ASCII only on purpose: Windows PowerShell 5.1 reads a script without a
  byte-order mark in the system code page.)
#>
param(
    [string[]]$Languages = @(),
    [string]$Out = (Join-Path $env:USERPROFILE 'Downloads\qvoice-voices-1'),
    [string]$Cache = 'C:\Users\Public\QVoice-binaries\indic-tiny',
    # Another bsdtar or GNU tar with bzip2, for testing off Windows.
    [string]$Tar = ''
)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
. (Join-Path $PSScriptRoot 'IndicTinyFiles.ps1')

if ($Languages.Count -eq 0) { $Languages = $IndicTinyLanguages }
$Languages = Get-IndicTinyLanguageList $Languages
# Windows' bsdtar, not another tar on the PATH (Git's can't write bzip2 the same way).
$tar = if ($Tar) { $Tar } else { Join-Path $env:SystemRoot 'System32\tar.exe' }
if (-not (Test-Path -LiteralPath $tar)) { throw "Windows' tar.exe isn't at $tar (it comes with Windows 10 1803 and later)." }
New-Item -ItemType Directory -Force -Path $Out | Out-Null
$work = Join-Path ([IO.Path]::GetTempPath()) 'qvoice-voices-build'

foreach ($code in $Languages) {
    $id = "indic-tiny-$code"
    $pins = Get-IndicTinyPins $code
    Write-Host "$id ($($pins.repo) at $($pins.revision.Substring(0, 8)))"
    $sources = Get-IndicTinySources $code $Cache

    if (Test-Path -LiteralPath $work) { Remove-Item -Recurse -Force -LiteralPath $work }
    $folder = Join-Path $work $id
    New-Item -ItemType Directory -Path $folder | Out-Null
    try {
        foreach ($name in $sources.Keys) { Copy-Item -LiteralPath $sources[$name] -Destination (Join-Path $folder $name) }
        Copy-Item -LiteralPath (Join-Path $PSScriptRoot "$id\indic-tiny.json") -Destination $folder
        $expected = @('LICENSE.md', 'flow_decoder.onnx', 'indic-tiny.json', 'text_encoder.onnx', 'vocoder.onnx') | Sort-Object

        $archive = Join-Path $Out "$id.tar.bz2"
        if (Test-Path -LiteralPath $archive) { Remove-Item -Force -LiteralPath $archive }
        Write-Host '  packing...'
        & $tar -cjf $archive -C $work $id
        if ($LASTEXITCODE -ne 0) { throw "tar failed with exit code $LASTEXITCODE" }

        # The app wants one top folder named like the voice, files only, no links.
        $listed = @(& $tar -tjf $archive | ForEach-Object { $_.TrimEnd('/') } | Where-Object { $_ -ne $id })
        if ($LASTEXITCODE -ne 0) { throw "tar couldn't read $archive back" }
        $names = @($listed | ForEach-Object { $_ -replace "^$([regex]::Escape($id))/", '' } | Sort-Object)
        if (($names -join ',') -ne ($expected -join ',') -or @($listed | Where-Object { -not $_.StartsWith("$id/") }).Count -ne 0) {
            throw "$archive holds an unexpected file list: $($listed -join ', ')"
        }
        Write-Host ("  {0:N1} MB, checked" -f ((Get-Item -LiteralPath $archive).Length / 1MB)) -ForegroundColor Green
    } finally {
        Remove-Item -Recurse -Force -LiteralPath $work -ErrorAction SilentlyContinue
    }
}

$sums = Get-ChildItem -LiteralPath $Out -Filter '*.tar.bz2' | Sort-Object Name | ForEach-Object { "$(Get-Sha256 $_.FullName)  $($_.Name)" }
$sums | Set-Content -Encoding ASCII -LiteralPath (Join-Path $Out 'SHA256SUMS.txt')
Write-Host "Done: $(@($sums).Count) archives and SHA256SUMS.txt in $Out" -ForegroundColor Green
