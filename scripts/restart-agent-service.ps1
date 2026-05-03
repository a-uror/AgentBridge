# AgentBridge Agent Service Restart Script (Windows)
# Handles locked JAR file issue

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "AgentBridge Agent Service Restart" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Find and kill existing agent-service process
Write-Host "[1/4] Stopping existing agent-service..." -ForegroundColor Yellow
$javaProcesses = Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object {
    $_.CommandLine -like "*agent-service*" -or 
    $_.MainWindowTitle -like "*agent-service*"
}

if ($javaProcesses) {
    foreach ($proc in $javaProcesses) {
        Write-Host "  Killing process $($proc.Id)..." -ForegroundColor Gray
        Stop-Process -Id $proc.Id -Force
    }
    Write-Host "  [OK] Processes stopped" -ForegroundColor Green
} else {
    Write-Host "  No running agent-service found" -ForegroundColor Gray
}

# Step 2: Wait for file lock to release
Write-Host ""
Write-Host "[2/4] Waiting for file locks to release..." -ForegroundColor Yellow
Start-Sleep -Seconds 10
Write-Host "  [OK] Wait complete" -ForegroundColor Green

# Step 3: Clean build with retry logic
Write-Host ""
Write-Host "[3/4] Cleaning build artifacts..." -ForegroundColor Yellow
Set-Location "agentbridge-backend/agent-service"

# Try clean with retries
$maxRetries = 3
$retryCount = 0
$cleanSuccess = $false

while ($retryCount -lt $maxRetries -and -not $cleanSuccess) {
    $retryCount++
    Write-Host "  Attempt $retryCount of $maxRetries..." -ForegroundColor Gray
    
    mvn clean -q 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        $cleanSuccess = $true
        Write-Host "  [OK] Clean successful" -ForegroundColor Green
    } else {
        if ($retryCount -lt $maxRetries) {
            $waitTime = $retryCount * 5
            Write-Host "  Clean failed, waiting $waitTime seconds..." -ForegroundColor Yellow
            Start-Sleep -Seconds $waitTime
        }
    }
}

# If clean still fails, offer manual deletion
if (-not $cleanSuccess) {
    Write-Host "  [WARNING] Clean failed after $maxRetries attempts" -ForegroundColor Yellow
    Write-Host "  Possible causes:" -ForegroundColor Yellow
    Write-Host "    - Windows Explorer has a handle on the JAR file" -ForegroundColor Gray
    Write-Host "    - Antivirus software is scanning the file" -ForegroundColor Gray
    Write-Host "    - File handle hasn't been released yet" -ForegroundColor Gray
    Write-Host ""
    Write-Host "  Would you like to force delete the target directory? (Y/N)" -ForegroundColor Yellow
    $response = Read-Host "  "
    
    if ($response -eq 'Y' -or $response -eq 'y') {
        Write-Host "  Attempting force delete..." -ForegroundColor Gray
        Remove-Item -Path "target" -Recurse -Force -ErrorAction SilentlyContinue
        if (Test-Path "target") {
            Write-Host "  [WARNING] Could not delete target directory" -ForegroundColor Yellow
            Write-Host "  Proceeding without clean (using existing build artifacts)" -ForegroundColor Yellow
        } else {
            Write-Host "  [OK] Target directory deleted" -ForegroundColor Green
            $cleanSuccess = $true
        }
    } else {
        Write-Host "  Proceeding without clean (using existing build artifacts)" -ForegroundColor Yellow
    }
}

# Step 4: Start in dev mode
Write-Host ""
Write-Host "[4/4] Starting agent-service in dev mode..." -ForegroundColor Yellow
Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "WATCH FOR THESE LOGS:" -ForegroundColor Cyan
Write-Host "  - 'TOOL CALLED: listOrders'" -ForegroundColor White
Write-Host "  - 'MCP REST CLIENT REQUEST'" -ForegroundColor White
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

mvn compile quarkus:dev

# Made with Bob
