# ═══════════════════════════════════════════════════════════════════════════════
# AgentBridge Backend Integration Test
# ═══════════════════════════════════════════════════════════════════════════════
# Tests that the agent is calling REAL backend services, not hallucinating data.
#
# This script:
# 1. Verifies all services are running
# 2. Tests direct backend endpoints
# 3. Tests agent chat with aggressive logging
# 4. Validates agent is calling MCP server
# 5. Validates MCP server is calling enterprise-service
#
# Run from project root: .\scripts\test-agent-backend-integration.ps1

Write-Host "╔═══════════════════════════════════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║         AgentBridge Backend Integration Test                              ║" -ForegroundColor Cyan
Write-Host "║         Testing: Agent → MCP Server → Enterprise Service                  ║" -ForegroundColor Cyan
Write-Host "╚═══════════════════════════════════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Continue"
$testsPassed = 0
$testsFailed = 0

function Test-Service {
    param(
        [string]$Name,
        [string]$Url,
        [string]$ExpectedContent
    )
    
    Write-Host "Testing $Name..." -NoNewline
    try {
        $response = Invoke-WebRequest -Uri $Url -Method GET -TimeoutSec 5 -UseBasicParsing
        if ($response.StatusCode -eq 200) {
            if ($ExpectedContent -and $response.Content -notmatch $ExpectedContent) {
                Write-Host " ❌ FAILED (unexpected content)" -ForegroundColor Red
                Write-Host "  Expected: $ExpectedContent" -ForegroundColor Yellow
                Write-Host "  Got: $($response.Content.Substring(0, [Math]::Min(100, $response.Content.Length)))" -ForegroundColor Yellow
                return $false
            }
            Write-Host " ✅ RUNNING" -ForegroundColor Green
            return $true
        } else {
            Write-Host " ❌ FAILED (status $($response.StatusCode))" -ForegroundColor Red
            return $false
        }
    } catch {
        Write-Host " ❌ NOT RUNNING" -ForegroundColor Red
        Write-Host "  Error: $($_.Exception.Message)" -ForegroundColor Yellow
        return $false
    }
}

function Test-Endpoint {
    param(
        [string]$Name,
        [string]$Url,
        [string]$Method = "GET",
        [hashtable]$Headers = @{},
        [string]$Body = $null
    )
    
    Write-Host "Testing $Name..." -NoNewline
    try {
        $params = @{
            Uri = $Url
            Method = $Method
            Headers = $Headers
            TimeoutSec = 120
            UseBasicParsing = $true
        }
        
        if ($Body) {
            $params.Body = $Body
            $params.ContentType = "application/json"
        }
        
        $response = Invoke-WebRequest @params
        
        if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 300) {
            Write-Host " ✅ SUCCESS (status $($response.StatusCode))" -ForegroundColor Green
            Write-Host "  Response preview: $($response.Content.Substring(0, [Math]::Min(200, $response.Content.Length)))" -ForegroundColor Gray
            return $true
        } else {
            Write-Host " ❌ FAILED (status $($response.StatusCode))" -ForegroundColor Red
            return $false
        }
    } catch {
        Write-Host " ❌ FAILED" -ForegroundColor Red
        Write-Host "  Error: $($_.Exception.Message)" -ForegroundColor Yellow
        if ($_.Exception.Response) {
            $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
            $responseBody = $reader.ReadToEnd()
            Write-Host "  Response: $responseBody" -ForegroundColor Yellow
        }
        return $false
    }
}

# ═══════════════════════════════════════════════════════════════════════════════
# STEP 1: Verify all services are running
# ═══════════════════════════════════════════════════════════════════════════════
Write-Host ""
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "STEP 1: Verifying Services Are Running" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""

$enterpriseRunning = Test-Service -Name "Enterprise Service (port 8090)" -Url "http://localhost:8090/q/health/live"
$mcpRunning = Test-Service -Name "MCP Server (port 9080)" -Url "http://localhost:9080/health"
$agentRunning = Test-Service -Name "Agent Service (port 8081)" -Url "http://localhost:8081/q/health/live"

if (-not $enterpriseRunning) {
    Write-Host ""
    Write-Host "❌ CRITICAL: Enterprise service not running!" -ForegroundColor Red
    Write-Host "   Start it: cd agentbridge-backend/enterprise-service && mvn quarkus:dev" -ForegroundColor Yellow
    exit 1
}

if (-not $mcpRunning) {
    Write-Host ""
    Write-Host "❌ CRITICAL: MCP server not running!" -ForegroundColor Red
    Write-Host "   Start it: cd agentbridge-backend/mcp-server && mvn liberty:dev" -ForegroundColor Yellow
    exit 1
}

if (-not $agentRunning) {
    Write-Host ""
    Write-Host "❌ CRITICAL: Agent service not running!" -ForegroundColor Red
    Write-Host "   Start it: cd agentbridge-backend/agent-service && mvn quarkus:dev" -ForegroundColor Yellow
    exit 1
}

# ═══════════════════════════════════════════════════════════════════════════════
# STEP 2: Test direct backend endpoints
# ═══════════════════════════════════════════════════════════════════════════════
Write-Host ""
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "STEP 2: Testing Direct Backend Endpoints" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""

# Test enterprise-service directly
if (Test-Endpoint -Name "GET /orders (enterprise-service)" -Url "http://localhost:8090/orders") {
    $testsPassed++
} else {
    $testsFailed++
}

# Test MCP server tool list
$mcpHeaders = @{
    "Authorization" = "Bearer demo-service-token"
}

if (Test-Endpoint -Name "POST /mcp/tools/list" -Url "http://localhost:9080/mcp/tools/list" -Method POST -Headers $mcpHeaders) {
    $testsPassed++
} else {
    $testsFailed++
}

# Test MCP server tool call
$toolCallBody = @{
    name = "listOrders"
    arguments = @{}
} | ConvertTo-Json

$toolCallHeaders = @{
    "Authorization" = "Bearer demo-service-token"
    "X-Request-ID" = [guid]::NewGuid().ToString()
}

if (Test-Endpoint -Name "POST /mcp/tools/call (listOrders)" -Url "http://localhost:9080/mcp/tools/call" -Method POST -Headers $toolCallHeaders -Body $toolCallBody) {
    $testsPassed++
} else {
    $testsFailed++
}

# ═══════════════════════════════════════════════════════════════════════════════
# STEP 3: Test agent chat endpoint
# ═══════════════════════════════════════════════════════════════════════════════
Write-Host ""
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "STEP 3: Testing Agent Chat Endpoint" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""

$llmKey = $env:LLM_API_KEY
if (-not $llmKey) {
    Write-Host "❌ LLM_API_KEY is not set. Export an OpenAI-compatible key to run chat tests." -ForegroundColor Red
    Write-Host "   Example: `$env:LLM_API_KEY = 'sk-...'" -ForegroundColor Yellow
    $testsFailed++
} else {

$sessionId = [guid]::NewGuid().ToString()
$chatBody = @{
    message = "list all orders"
    sessionId = $sessionId
} | ConvertTo-Json
$llmHeaders = @{ "X-LLM-API-Key" = $llmKey }

Write-Host "Sending chat message: 'list all orders'" -ForegroundColor Cyan
Write-Host "Session ID: $sessionId" -ForegroundColor Gray
Write-Host ""
Write-Host "⚠️  WATCH THE AGENT SERVICE LOGS FOR:" -ForegroundColor Yellow
Write-Host "   1. '========================================'" -ForegroundColor Yellow
Write-Host "   2. 'TOOL CALLED: listOrders'" -ForegroundColor Yellow
Write-Host "   3. 'MCP REST CLIENT REQUEST'" -ForegroundColor Yellow
Write-Host "   4. 'MCP REST CLIENT RESPONSE'" -ForegroundColor Yellow
Write-Host ""
Write-Host "If you DON'T see these logs, the agent is HALLUCINATING!" -ForegroundColor Red
Write-Host ""

if (Test-Endpoint -Name "POST /api/chat" -Url "http://localhost:8081/api/chat" -Method POST -Headers $llmHeaders -Body $chatBody) {
    $testsPassed++
    Write-Host ""
    Write-Host "✅ Agent responded successfully" -ForegroundColor Green
    Write-Host ""
    Write-Host "NOW CHECK THE LOGS:" -ForegroundColor Yellow
    Write-Host "  1. Did you see 'TOOL CALLED: listOrders'?" -ForegroundColor Yellow
    Write-Host "  2. Did you see 'MCP REST CLIENT REQUEST'?" -ForegroundColor Yellow
    Write-Host "  3. Did you see 'MCP REST CLIENT RESPONSE'?" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "If NO to any of these, the agent is NOT calling the backend!" -ForegroundColor Red
} else {
    $testsFailed++
}

# ═══════════════════════════════════════════════════════════════════════════════
# STEP 4: Test order cancellation
# ═══════════════════════════════════════════════════════════════════════════════
Write-Host ""
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "STEP 4: Testing Order Cancellation" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""

$cancelBody = @{
    message = "cancel order 1003"
    sessionId = $sessionId
} | ConvertTo-Json

Write-Host "Sending chat message: 'cancel order 1003'" -ForegroundColor Cyan
Write-Host ""

if (Test-Endpoint -Name "POST /api/chat (cancel)" -Url "http://localhost:8081/api/chat" -Method POST -Headers $llmHeaders -Body $cancelBody) {
    $testsPassed++
    
    # Verify the order was actually cancelled
    Write-Host ""
    Write-Host "Verifying order 1003 was actually cancelled..." -NoNewline
    try {
        $orderResponse = Invoke-WebRequest -Uri "http://localhost:8090/orders/1003" -Method GET -UseBasicParsing
        $order = $orderResponse.Content | ConvertFrom-Json
        
        if ($order.status -eq "CANCELLED") {
            Write-Host " ✅ VERIFIED (status is CANCELLED)" -ForegroundColor Green
            $testsPassed++
        } else {
            Write-Host " ❌ FAILED (status is $($order.status), expected CANCELLED)" -ForegroundColor Red
            Write-Host "  This means the agent confirmed cancellation but didn't actually call the backend!" -ForegroundColor Red
            $testsFailed++
        }
    } catch {
        Write-Host " ❌ FAILED (couldn't verify)" -ForegroundColor Red
        $testsFailed++
    }
} else {
    $testsFailed++
}

} # end if LLM_API_KEY

# ═══════════════════════════════════════════════════════════════════════════════
# SUMMARY
# ═══════════════════════════════════════════════════════════════════════════════
Write-Host ""
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "TEST SUMMARY" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""
Write-Host "Tests Passed: $testsPassed" -ForegroundColor Green
Write-Host "Tests Failed: $testsFailed" -ForegroundColor $(if ($testsFailed -eq 0) { "Green" } else { "Red" })
Write-Host ""

if ($testsFailed -eq 0) {
    Write-Host "✅ ALL TESTS PASSED!" -ForegroundColor Green
    Write-Host ""
    Write-Host "The agent is correctly calling real backend services." -ForegroundColor Green
    exit 0
} else {
    Write-Host "❌ SOME TESTS FAILED!" -ForegroundColor Red
    Write-Host ""
    Write-Host "Check the agent service logs for:" -ForegroundColor Yellow
    Write-Host "  - 'TOOL CALLED' messages" -ForegroundColor Yellow
    Write-Host "  - 'MCP REST CLIENT REQUEST/RESPONSE' messages" -ForegroundColor Yellow
    Write-Host "  - Any exceptions or errors" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "If you don't see these logs, the agent is hallucinating data!" -ForegroundColor Red
    exit 1
}

