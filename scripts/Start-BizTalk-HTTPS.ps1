param(
    [string]$BackendPath = (Join-Path $PSScriptRoot "..\backend"),
    [switch]$SkipBackendStart
)

$ErrorActionPreference = "Stop"
$utf8 = [System.Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding = $utf8
$OutputEncoding = $utf8
$runtimePath = Join-Path $PSScriptRoot "..\runtime"
New-Item -ItemType Directory -Force -Path $runtimePath | Out-Null
$backendLog = Join-Path $runtimePath "backend.log"
$backendErrorLog = Join-Path $runtimePath "backend-error.log"

function Test-BizTalkHealth {
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:8080/health" -TimeoutSec 5
        return $response.StatusCode -eq 200
    } catch {
        return $false
    }
}

if (-not (Test-BizTalkHealth)) {
    if ($SkipBackendStart) {
        throw "8080 포트의 BizTalk 백엔드가 실행 중이 아닙니다."
    }
    $gradle = Join-Path $BackendPath "gradlew.bat"
    if (-not (Test-Path -LiteralPath $gradle)) {
        throw "백엔드 실행 파일을 찾지 못했습니다: $gradle"
    }
    Write-Host "BizTalk 백엔드를 시작합니다..." -ForegroundColor Cyan
    $backendProcess = Start-Process -FilePath $gradle -ArgumentList "bootRun" -WorkingDirectory $BackendPath -RedirectStandardOutput $backendLog -RedirectStandardError $backendErrorLog -WindowStyle Hidden -PassThru
    Set-Content -LiteralPath (Join-Path $runtimePath "backend.pid") -Value $backendProcess.Id
    $ready = $false
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        Start-Sleep -Seconds 2
        if (Test-BizTalkHealth) { $ready = $true; break }
        if ($backendProcess.HasExited) { break }
    }
    if (-not $ready) {
        throw "백엔드를 시작하지 못했습니다. 로그를 확인하세요: $backendErrorLog"
    }
}

$npx = (Get-Command npx.cmd -ErrorAction SilentlyContinue).Source
if (-not $npx) { $npx = (Get-Command npx -ErrorAction SilentlyContinue).Source }
if (-not $npx) { throw "Node.js의 npx를 찾지 못했습니다. Node.js 18 이상을 설치하세요." }

Write-Host ""
Write-Host "Starting the BizTalk HTTPS tunnel..." -ForegroundColor Green
Write-Host "Keep this window open while other people use the app." -ForegroundColor Yellow
Write-Host "When the URL appears, send the COPY THIS URL value to the app user." -ForegroundColor Yellow
Write-Host ""

$urlFile = Join-Path $runtimePath "current-tunnel-url.txt"
Remove-Item -LiteralPath $urlFile -Force -ErrorAction SilentlyContinue
& $npx --yes wrangler tunnel quick-start "http://127.0.0.1:8080" 2>&1 | ForEach-Object {
    $line = $_.ToString()
    Write-Host $line
    if ($line -match 'https://[a-z0-9-]+\.trycloudflare\.com') {
        $publicUrl = $Matches[0]
        Set-Content -LiteralPath $urlFile -Value $publicUrl -Encoding utf8
        Write-Host ""
        Write-Host "============================================================" -ForegroundColor Cyan
        Write-Host "COPY THIS URL: $publicUrl" -ForegroundColor Cyan
        Write-Host "Saved to: $urlFile" -ForegroundColor DarkGray
        Write-Host "============================================================" -ForegroundColor Cyan
        Write-Host ""
    }
}
