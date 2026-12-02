Write-Host "OpenAI API 테스트 시작..." -ForegroundColor Green

# 1. 서버 헬스 체크
Write-Host "`n1. 서버 헬스 체크 테스트..." -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/health" -Method GET -TimeoutSec 5
    Write-Host "✅ 서버가 정상적으로 실행 중입니다." -ForegroundColor Green
    Write-Host "응답: $response" -ForegroundColor Cyan
} catch {
    Write-Host "❌ 서버 연결 실패: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

# 2. AI 피드백 API 테스트
Write-Host "`n2. AI 피드백 API 테스트..." -ForegroundColor Yellow
try {
    $body = @{
        userInput = "I want to discuss the project delay with you"
        context = "business_meeting"
    } | ConvertTo-Json

    $response = Invoke-RestMethod -Uri "http://localhost:8080/ai/feedback/simple" -Method POST -Body $body -ContentType "application/json" -TimeoutSec 30
    
    Write-Host "✅ AI 피드백 API 응답 성공!" -ForegroundColor Green
    Write-Host "응답 내용:" -ForegroundColor Cyan
    Write-Host $response.feedback -ForegroundColor White
    
} catch {
    Write-Host "❌ AI 피드백 API 호출 실패: $($_.Exception.Message)" -ForegroundColor Red
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $responseBody = $reader.ReadToEnd()
        Write-Host "오류 응답: $responseBody" -ForegroundColor Red
    }
}

# 3. 상세 AI 피드백 API 테스트
Write-Host "`n3. 상세 AI 피드백 API 테스트..." -ForegroundColor Yellow
try {
    $body = @{
        userInput = "I think we should postpone the deadline"
        context = "business_meeting"
    } | ConvertTo-Json

    $response = Invoke-RestMethod -Uri "http://localhost:8080/ai/feedback" -Method POST -Body $body -ContentType "application/json" -TimeoutSec 30
    
    Write-Host "✅ 상세 AI 피드백 API 응답 성공!" -ForegroundColor Green
    Write-Host "응답 내용:" -ForegroundColor Cyan
    $response | ConvertTo-Json -Depth 3 | Write-Host -ForegroundColor White
    
} catch {
    Write-Host "❌ 상세 AI 피드백 API 호출 실패: $($_.Exception.Message)" -ForegroundColor Red
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $responseBody = $reader.ReadToEnd()
        Write-Host "오류 응답: $responseBody" -ForegroundColor Red
    }
}

Write-Host "`n테스트 완료!" -ForegroundColor Green
