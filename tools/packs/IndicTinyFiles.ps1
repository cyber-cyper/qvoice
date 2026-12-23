<#
  Shared by Install-IndicTiny.ps1 and Build-IndicTinyArchives.ps1 (dot-sourced):
  each Indic Tiny language's model files, downloaded from the publisher's
  Hugging Face repo at the revision pinned in tools\packs\indic-tiny-<code>\pins.json
  into a cache folder named by SHA-256, and checked against the pins every
  time they are used. The 54 MB vocoder is the same file for every language,
  so it is downloaded once.
  (ASCII only on purpose: Windows PowerShell 5.1 reads a script without a
  byte-order mark in the system code page.)
#>

# Model file in the publisher's repo -> its name in a QVoice pack.
$IndicTinyPackFiles = [ordered]@{
    'onnx/text_encoder.onnx' = 'text_encoder.onnx'
    'onnx/flow_decoder.onnx' = 'flow_decoder.onnx'
    'onnx/vocoder.onnx'      = 'vocoder.onnx'
    'LICENSE.md'             = 'LICENSE.md'
}
# Tamil joined in slice 53 (QVoice's release voices-2), Indian English in slice 56 (voices-3); the others are in voices-1.
$IndicTinyLanguages = 'hi', 'bn', 'mr', 'te', 'gu', 'kn', 'or', 'ml', 'pa', 'as', 'ta', 'en'

function Get-Sha256([string]$path) { (Get-FileHash -Algorithm SHA256 -LiteralPath $path).Hash.ToLowerInvariant() }

# "hi,bn" or @('hi','bn') -> checked language codes.
function Get-IndicTinyLanguageList([string[]]$languages) {
    $list = @($languages | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim().ToLowerInvariant() } | Where-Object { $_ })
    foreach ($code in $list) {
        if (-not (Test-Path -LiteralPath (Join-Path $PSScriptRoot "indic-tiny-$code\pins.json"))) {
            throw "No pack description for '$code'. Choose from: $($IndicTinyLanguages -join ' ')."
        }
    }
    return $list
}

function Get-IndicTinyPins([string]$code) {
    Get-Content -Raw -Encoding UTF8 -LiteralPath (Join-Path $PSScriptRoot "indic-tiny-$code\pins.json") | ConvertFrom-Json
}

# A file in the cache, named by its SHA-256: downloaded once, checked every time.
function Get-PinnedFile([string]$cache, [string]$repo, [string]$revision, [string]$path, [string]$sha) {
    New-Item -ItemType Directory -Force -Path $cache | Out-Null
    $file = Join-Path $cache "$sha$([IO.Path]::GetExtension($path))"
    if ((Test-Path -LiteralPath $file) -and ((Get-Sha256 $file) -eq $sha)) { return $file }
    $part = "$file.part"
    Write-Host "  downloading $path ..."
    Invoke-WebRequest -UseBasicParsing "https://huggingface.co/$repo/resolve/$revision/$path" -OutFile $part
    if ((Get-Sha256 $part) -ne $sha) {
        Remove-Item -Force -LiteralPath $part
        throw "$repo $path doesn't match its pinned SHA-256; nothing was changed."
    }
    Move-Item -Force -LiteralPath $part -Destination $file
    return $file
}

# Pack file name -> checked file in the cache, for one language.
function Get-IndicTinySources([string]$code, [string]$cache) {
    $pins = Get-IndicTinyPins $code
    $sources = [ordered]@{}
    foreach ($path in $IndicTinyPackFiles.Keys) {
        $sources[$IndicTinyPackFiles[$path]] = Get-PinnedFile $cache $pins.repo $pins.revision $path $pins.files.$path
    }
    return $sources
}
