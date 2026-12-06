$ErrorActionPreference = "Stop"
$projectPath = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$webPath = Join-Path $projectPath "web"
$androidPath = Join-Path $webPath "android"
$outputPath = Join-Path $projectPath "dist"

Push-Location $webPath
try {
    npm run build
    if ($LASTEXITCODE -ne 0) { throw "웹 빌드에 실패했습니다." }
    npx cap sync android
    if ($LASTEXITCODE -ne 0) { throw "Android 동기화에 실패했습니다." }
} finally {
    Pop-Location
}

Push-Location $androidPath
try {
    .\gradlew.bat assembleDebug
    if ($LASTEXITCODE -ne 0) { throw "Android APK 빌드에 실패했습니다." }
} finally {
    Pop-Location
}

New-Item -ItemType Directory -Force -Path $outputPath | Out-Null
$sourceApk = Join-Path $androidPath "app\build\outputs\apk\debug\app-debug.apk"
$targetApk = Join-Path $outputPath "BizTalk-AI-1.0-tester.apk"
Copy-Item -LiteralPath $sourceApk -Destination $targetApk -Force
Write-Host "테스터용 APK 생성 완료: $targetApk" -ForegroundColor Green
