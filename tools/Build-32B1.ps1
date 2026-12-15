& {
    $ErrorActionPreference = "Stop"
    $gradle = "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat"
    $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
    $serial = "RZ8R81PTYHV"
    $zip = Get-ChildItem -LiteralPath "$env:USERPROFILE\Downloads" -File |
        Where-Object { $_.Name -match '^QVoice-slice32B1-src( \(\d+\))?\.zip$' } |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $zip) { throw "Download QVoice-slice32B1-src.zip first." }
    Expand-Archive -Force -LiteralPath $zip.FullName -DestinationPath "C:\Users\Public\QVoice-slice02-fix1-src"
    Set-Location "C:\Users\Public\QVoice-slice02-fix1-src\QVoice"
    "sdk.dir=C:/Users/Public/sdk" | Set-Content local.properties -Encoding ASCII
    powershell -ExecutionPolicy Bypass -File tools\get-binaries.ps1
    if ($LASTEXITCODE -ne 0) { throw "Binary verification failed" }
    & $gradle test assembleDebug --continue
    if ($LASTEXITCODE -ne 0) { throw "Tests or build failed" }
    Write-Host "QVOICE SLICE 32B1 BUILD AND TESTS PASSED" -ForegroundColor Green
    # Avoid get-state stderr terminating Windows PowerShell 5.1 when offline.
    $ErrorActionPreference = "Continue"
    try {
        & $adb start-server
        $startExit = $LASTEXITCODE
        if ($startExit -ne 0) { Write-Warning "Build passed; ADB startup failed"; return }
        $devices = @(& $adb devices -l)
        $deviceExit = $LASTEXITCODE
        $devices | Write-Host
        $online = $devices | Where-Object { $_ -match ('^' + [regex]::Escape($serial) + '\s+device(?:\s|$)') }
        if ($deviceExit -ne 0 -or -not $online) {
            Write-Warning "Build passed; phone offline or unavailable. Reconnect and retry installation only."
            return
        }
        & $adb -s $serial install --no-streaming -r ".\app\build\outputs\apk\debug\app-debug.apk"
        if ($LASTEXITCODE -ne 0) { throw "Build passed; APK installation failed" }
        Write-Host "QVOICE BUILD, TESTS AND INSTALLATION SUCCESSFUL" -ForegroundColor Green
    } finally { $ErrorActionPreference = "Stop" }
}
