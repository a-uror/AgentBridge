# Test script for ChatAuditFilter
# This script sends test requests to the agent-service and verifies audit logs

Write-Host "=== Chat Audit Filter Test Script ===" -ForegroundColor Cyan
Write-Host ""

$llmKey = $env:LLM_API_KEY
if (-not $llmKey) {
    Write-Host "✗ Set LLM_API_KEY to an OpenAI-compatible key before running chat tests." -ForegroundColor Red
    exit 1
}
$llmHeaders = @{ "X-LLM-API-Key" = $llmKey }

# Check if agent-service is running
Write-Host "1. Checking if agent-service is running on port 8081..." -ForegroundColor Yellow
$serviceRunning = $false
try {
    $response = Invoke-WebRequest -Uri http://localhost:8081/q/health/live -Method GET -ErrorAction Stop
    if ($response.StatusCode -eq 200) {
        Write-Host "   ✓ Agent-service is running" -ForegroundColor Green
        $serviceRunning = $true
    }
} catch {
    Write-Host "   ✗ Agent-service is NOT running" -ForegroundColor Red
    Write-Host "   Please start it with: mvn quarkus:dev -pl agent-service" -ForegroundColor Yellow
    exit 1
}

Write-Host ""

# Test 1: Simple chat request with session ID
Write-Host "2. Test 1: Chat request with session ID" -ForegroundColor Yellow
$body1 = @{
    message = "Hello, this is a test message for audit logging"
    sessionId = "test-session-001"
} | ConvertTo-Json

try {
    $response1 = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
        -Method POST `
        -Headers $llmHeaders `
        -ContentType "application/json" `
        -Body $body1 `
        -ErrorAction Stop
    
    Write-Host "   ✓ Request successful" -ForegroundColor Green
    Write-Host "   Response: $($response1.reply.Substring(0, [Math]::Min(100, $response1.reply.Length)))..." -ForegroundColor Gray
    Write-Host "   Processing time: $($response1.processingTimeMs)ms" -ForegroundColor Gray
} catch {
    Write-Host "   ✗ Request failed: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host ""

# Test 2: Chat request without session ID (should use default)
Write-Host "3. Test 2: Chat request without session ID" -ForegroundColor Yellow
$body2 = @{
    message = "Test without session ID"
} | ConvertTo-Json

try {
    $response2 = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
        -Method POST `
        -Headers $llmHeaders `
        -ContentType "application/json" `
        -Body $body2 `
        -ErrorAction Stop
    
    Write-Host "   ✓ Request successful" -ForegroundColor Green
    Write-Host "   Response: $($response2.reply.Substring(0, [Math]::Min(100, $response2.reply.Length)))..." -ForegroundColor Gray
} catch {
    Write-Host "   ✗ Request failed: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host ""

# Test 3: Long message (should be truncated in logs)
Write-Host "4. Test 3: Long message (truncation test)" -ForegroundColor Yellow
$longMessage = "A" * 300  # 300 characters
$body3 = @{
    message = $longMessage
    sessionId = "test-truncation"
} | ConvertTo-Json

try {
    $response3 = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
        -Method POST `
        -Headers $llmHeaders `
        -ContentType "application/json" `
        -Body $body3 `
        -ErrorAction Stop
    
    Write-Host "   ✓ Request successful" -ForegroundColor Green
    Write-Host "   Message length: 300 chars (should be truncated to 200 in logs)" -ForegroundColor Gray
} catch {
    Write-Host "   ✗ Request failed: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host ""

# Test 4: Health check (should NOT be audited)
Write-Host "5. Test 4: Health check (should NOT generate audit log)" -ForegroundColor Yellow
try {
    $response4 = Invoke-WebRequest -Uri http://localhost:8081/q/health/live -Method GET -ErrorAction Stop
    Write-Host "   ✓ Health check successful" -ForegroundColor Green
    Write-Host "   Status: $($response4.StatusCode)" -ForegroundColor Gray
} catch {
    Write-Host "   ✗ Health check failed" -ForegroundColor Red
}

Write-Host ""
Write-Host "=== Test Complete ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "Expected Audit Log Entries:" -ForegroundColor Yellow
Write-Host "  [AUDIT] sessionId=test-session-001 message=\"Hello, this is a test message for audit logging\" status=200 durationMs=XXX toolsUsed=true/false"
Write-Host "  [AUDIT] sessionId=default-session message=\"Test without session ID\" status=200 durationMs=XXX toolsUsed=true/false"
Write-Host "  [AUDIT] sessionId=test-truncation message=\"AAAA...\" status=200 durationMs=XXX toolsUsed=true/false"
Write-Host ""
Write-Host "To view audit logs, check the Quarkus console output or run:" -ForegroundColor Yellow
Write-Host "  Get-Content target/quarkus.log | Select-String '\[AUDIT\]'" -ForegroundColor Gray
Write-Host ""

