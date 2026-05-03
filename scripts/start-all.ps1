# AgentBridge -- Start All Services
# Compatible with PowerShell 5.1 and 7+
#
# Invoke from the repo root:
#   powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1  (PS 5.1)
#   pwsh       -ExecutionPolicy Bypass -File scripts\start-all.ps1  (PS 7, preferred)
#
# Debug notes (Ubuntu origin):
#   - .env files may use LF line endings; values are trimmed of \r below.
#   - server.env is written with LF so Liberty parses it consistently on
#     both Windows and if this repo is ever run under WSL/Ubuntu.
#   - Maven commands are identical to start-all.sh; only path separators differ.

$ErrorActionPreference = 'Stop'

$RootDir    = (Resolve-Path "$PSScriptRoot\..").Path
$BackendDir = Join-Path $RootDir    'agentbridge-backend'
$LogsDir    = Join-Path $RootDir    'logs'
$LibertyLog = Join-Path $BackendDir 'mcp-server\target\liberty\wlp\usr\servers\defaultServer\logs\messages.log'

$null = New-Item -ItemType Directory -Force -Path $LogsDir

# ── Kill leftover processes ───────────────────────────────────────────────────
Write-Host 'Clearing processes on ports 8090 / 9080 / 8081...' -ForegroundColor Gray

foreach ($port in 8090, 9080, 8081) {
    netstat -ano 2>$null |
        Where-Object { $_ -match ":$port\s" } |
        ForEach-Object {
            $pidVal = ($_.Trim() -split '\s+')[-1]
            if ($pidVal -match '^\d+$' -and [int]$pidVal -ne 0) {
                Stop-Process -Id ([int]$pidVal) -Force -ErrorAction SilentlyContinue
            }
        }
}

# Kill orphaned Liberty JVMs by command line.
# After a BUILD FAILURE the Liberty JVM subprocess survives Maven; it may
# release port 9080 after the app-deploy error so the port scan above misses it.
# A new liberty:dev connects to the orphan, skips JVM launch, and times out.
Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'defaultServer|ws-server\.jar' } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host "  Killed orphaned Liberty JVM PID $($_.ProcessId)" -ForegroundColor Gray
    }

Start-Sleep -Seconds 2

# ── Load .env ────────────────────────────────────────────────────────────────
# Values are trimmed of \r to handle LF-only files created on Ubuntu.
$envFile = Join-Path $RootDir '.env'
if (Test-Path $envFile) {
    Get-Content $envFile |
        Where-Object { $_ -match '^\s*[^#\s]' -and $_ -match '=' } |
        ForEach-Object {
            $k, $v = $_ -split '=', 2
            [System.Environment]::SetEnvironmentVariable(
                $k.Trim().TrimEnd("`r"),
                $v.Trim().TrimEnd("`r"),
                'Process'
            )
        }
    Copy-Item $envFile (Join-Path $BackendDir 'enterprise-service\.env') -Force
    Copy-Item $envFile (Join-Path $BackendDir 'agent-service\.env')      -Force
    Write-Host '.env loaded' -ForegroundColor Green
} else {
    Write-Host 'WARNING: No .env file -- services will start with dev defaults.' -ForegroundColor Yellow
}

$token = if ($env:MCP_SERVICE_TOKEN) { $env:MCP_SERVICE_TOKEN } else { 'dev-service-token' }

Write-Host ''
Write-Host '=== AgentBridge - Starting All Services ===' -ForegroundColor Cyan

# ── Helpers ───────────────────────────────────────────────────────────────────

function Start-MvnService {
    param([string]$MvnArgs, [string]$WorkDir, [string]$LogFile)
    # cmd.exe /c merges stdout + stderr into a single log file.
    $proc = Start-Process cmd.exe `
        -ArgumentList '/c', "mvn $MvnArgs > `"$LogFile`" 2>&1" `
        -WorkingDirectory $WorkDir -PassThru -WindowStyle Hidden
    Write-Host "  PID $($proc.Id)  ->  $LogFile" -ForegroundColor Gray
    $proc
}

function Wait-ForUrl {
    param(
        [string]   $Url,
        [string]   $Method     = 'GET',
        [hashtable]$Headers    = @{},
        [string]   $Label,
        [int]      $Retries    = 30,
        [int]      $DelaySec   = 2
    )
    Write-Host "  Waiting for $Label..." -NoNewline
    for ($i = 0; $i -lt $Retries; $i++) {
        try {
            $r = Invoke-WebRequest -Uri $Url -Method $Method -Headers $Headers `
                -UseBasicParsing -TimeoutSec 3 -ErrorAction Stop
            if ($r.StatusCode -lt 500) {
                Write-Host ' OK' -ForegroundColor Green
                return $true
            }
        } catch { }
        Write-Host '.' -NoNewline
        Start-Sleep $DelaySec
    }
    Write-Host ' FAILED' -ForegroundColor Red
    return $false
}

function Show-LogTail {
    param([string]$Path, [int]$Lines = 25, [string]$Label)
    Write-Host ''
    Write-Host "  --- Last $Lines lines of $Label ---" -ForegroundColor Yellow
    if (Test-Path $Path) {
        Get-Content $Path | Select-Object -Last $Lines | ForEach-Object { Write-Host "  $_" }
    } else {
        Write-Host "  (log not found: $Path)" -ForegroundColor Red
    }
    Write-Host '  ---' -ForegroundColor Yellow
    Write-Host ''
}

# ── 1. enterprise-service  :8090 ─────────────────────────────────────────────
Write-Host ''
Write-Host '[1/3] Starting enterprise-service on :8090' -ForegroundColor Yellow

$eLog  = Join-Path $LogsDir 'enterprise-service.log'
$eProc = Start-MvnService 'quarkus:dev -Ddebug=false' `
    (Join-Path $BackendDir 'enterprise-service') $eLog

if (-not (Wait-ForUrl 'http://localhost:8090/orders' `
        -Headers @{'X-Service-Token' = $token} `
        -Label 'enterprise-service' -Retries 30 -DelaySec 2)) {
    Show-LogTail $eLog 30 'enterprise-service.log'
    Write-Host 'Fix the error above then re-run the script.' -ForegroundColor Red
    exit 1
}

# ── 2. mcp-server  :9080 ─────────────────────────────────────────────────────
Write-Host ''
Write-Host '[2/3] Starting mcp-server on :9080' -ForegroundColor Yellow

$LibertyServerDir = Join-Path $BackendDir 'mcp-server\target\liberty\wlp\usr\servers\defaultServer'
$LibertyWorkarea  = Join-Path $LibertyServerDir 'workarea'
$WarXml           = Join-Path $LibertyServerDir 'apps\mcp-server.war.xml'
$ServerEnvFile    = Join-Path $LibertyServerDir 'server.env'

# 0. Re-kill any Liberty JVMs RIGHT NOW (the start-of-script kill ran ~30 s ago
#    while we were waiting for enterprise-service; a JVM may be alive again
#    holding workarea handles).
Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'defaultServer|ws-server\.jar' } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host "  Killed stray Liberty JVM PID $($_.ProcessId)" -ForegroundColor Gray
    }
Start-Sleep -Seconds 2

# 1. Purge OSGi bundle cache + .sRunning lock files.
#    With stale lock files liberty:dev thinks the server is already running,
#    skips JVM launch, and times out after 40 s waiting for CWWKZ0001I.
#
#    IMPORTANT: use `cmd /c rmdir /S /Q` instead of Remove-Item.
#    Liberty's OSGi cache creates paths longer than Windows MAX_PATH (260
#    chars). PowerShell Remove-Item silently bails on those, leaving lock
#    files behind. cmd's rmdir uses the long-path-aware native API.
#    OneDrive paths (C:\Users\...\OneDrive\...) make this worse and may also
#    hold sync handles. Best long-term fix: move project out of OneDrive.
if (Test-Path $LibertyWorkarea) {
    cmd /c "rmdir /S /Q `"$LibertyWorkarea`"" 2>&1 | Out-Null
    if (Test-Path $LibertyWorkarea) {
        Write-Host '  WARNING: workarea still exists after rmdir -- a JVM is still holding handles' -ForegroundColor Red
        Write-Host '  Try: close VS Code, pause OneDrive sync, then re-run.' -ForegroundColor Red
        exit 1
    }
    Write-Host '  Cleared Liberty workarea (long-path-safe rmdir)' -ForegroundColor Gray
}

# 2. Remove war.xml to prevent the headRegion race condition.
#    If war.xml exists when workarea is empty, the app monitor deploys the WAR
#    at ~6 s while feature initialisation finishes at ~7 s, causing
#    CWWKZ0002E: headRegion must not be null.
if (Test-Path $WarXml) {
    Remove-Item $WarXml -Force -ErrorAction SilentlyContinue
    Write-Host '  Removed mcp-server.war.xml (prevents premature deployment)' -ForegroundColor Gray
}

# Also nuke the previous run's messages.log so we don't get confused by stale entries
Remove-Item (Join-Path $LibertyServerDir 'logs\messages.log') -Force -ErrorAction SilentlyContinue
Remove-Item (Join-Path $LibertyServerDir 'logs\console.log')  -Force -ErrorAction SilentlyContinue

# 3. Inject MCP_SERVICE_TOKEN into server.env.
#    Liberty does not inherit Maven process environment variables.
#    Written with LF line endings for cross-platform consistency (Ubuntu / WSL).
if (Test-Path $ServerEnvFile) {
    $found   = $false
    $updated = Get-Content $ServerEnvFile | ForEach-Object {
        if ($_ -match '^MCP_SERVICE_TOKEN=') { $found = $true; "MCP_SERVICE_TOKEN=$token" }
        else { $_ }
    }
    if (-not $found) { $updated += "MCP_SERVICE_TOKEN=$token" }
    [System.IO.File]::WriteAllText($ServerEnvFile, ($updated -join "`n") + "`n",
        [System.Text.Encoding]::ASCII)
    Write-Host '  Wrote MCP_SERVICE_TOKEN to Liberty server.env' -ForegroundColor Gray
}

$mLog  = Join-Path $LogsDir 'mcp-server.log'
$mProc = Start-MvnService 'liberty:dev' (Join-Path $BackendDir 'mcp-server') $mLog

if (-not (Wait-ForUrl 'http://localhost:9080/mcp/tools/list' -Method POST `
        -Headers @{'Authorization' = 'Bearer test'; 'Content-Type' = 'application/json'} `
        -Label 'mcp-server' -Retries 40 -DelaySec 3)) {
    Show-LogTail $mLog 20 'mcp-server.log (Maven)'
    if (Test-Path $LibertyLog) {
        Copy-Item $LibertyLog (Join-Path $LogsDir 'liberty-messages.log') -Force
        Show-LogTail (Join-Path $LogsDir 'liberty-messages.log') 40 'liberty-messages.log'
    }
    Write-Host 'Fix the error above then re-run the script.' -ForegroundColor Red
    exit 1
}

# Trigger scanner: reads enterprise-service OpenAPI and populates tool registry
Write-Host '  Registering MCP tools from enterprise OpenAPI...' -NoNewline
try {
    $r = Invoke-RestMethod 'http://localhost:9080/mcp/refresh' -Method POST `
        -Headers @{'Authorization' = 'Bearer test'; 'Content-Type' = 'application/json'} `
        -ErrorAction Stop
    Write-Host " $($r.total) tools registered" -ForegroundColor Green
} catch {
    Write-Host " refresh failed (non-fatal): $($_.Exception.Message)" -ForegroundColor Yellow
}

if (Test-Path $LibertyLog) {
    Copy-Item $LibertyLog (Join-Path $LogsDir 'liberty-messages.log') -Force
}

# ── 3. agent-service  :8081 ──────────────────────────────────────────────────
Write-Host ''
Write-Host '[3/3] Starting agent-service on :8081' -ForegroundColor Yellow

$aLog  = Join-Path $LogsDir 'agent-service.log'
$aProc = Start-MvnService 'quarkus:dev -Ddebug=false' `
    (Join-Path $BackendDir 'agent-service') $aLog

if (-not (Wait-ForUrl 'http://localhost:8081/q/health/live' `
        -Label 'agent-service' -Retries 30 -DelaySec 2)) {
    Show-LogTail $aLog 30 'agent-service.log'
    Write-Host 'Fix the error above then re-run the script.' -ForegroundColor Red
    exit 1
}

# ── All up ────────────────────────────────────────────────────────────────────
$libertyMessages = Join-Path $LogsDir 'liberty-messages.log'

Write-Host ''
Write-Host '=============================================' -ForegroundColor Cyan
Write-Host '  All services running' -ForegroundColor Cyan
Write-Host '=============================================' -ForegroundColor Cyan
Write-Host ''
Write-Host '  Enterprise OpenAPI  ->  http://localhost:8090/q/swagger-ui'
Write-Host '  MCP Audit log       ->  http://localhost:9080/mcp/audit'
Write-Host '  Agent Swagger UI    ->  http://localhost:8081/q/swagger-ui'
Write-Host ''
Write-Host '  START THE FRONTEND (new terminal):' -ForegroundColor Green
Write-Host '    cd agentbridge-frontend\dashboard' -ForegroundColor Green
Write-Host '    npm run dev'                        -ForegroundColor Green
Write-Host '    open http://localhost:5173'         -ForegroundColor Green
Write-Host ''
Write-Host '  WATCH LOGS (new terminal per service):' -ForegroundColor Gray
Write-Host "    Get-Content '$eLog' -Wait"
Write-Host "    Get-Content '$mLog' -Wait"
Write-Host "    Get-Content '$aLog' -Wait"
Write-Host "    Get-Content '$libertyMessages' -Wait"
Write-Host ''
Write-Host 'Press Ctrl+C to stop all services.' -ForegroundColor Red

# ── Keep-alive loop ───────────────────────────────────────────────────────────
try {
    while ($true) {
        Start-Sleep -Seconds 5
        if (Test-Path $LibertyLog) {
            Copy-Item $LibertyLog $libertyMessages -Force -ErrorAction SilentlyContinue
        }
        if ($eProc.HasExited) {
            Write-Host "  WARNING: enterprise-service exited (code $($eProc.ExitCode)). Check: $eLog" -ForegroundColor Red
        }
        if ($mProc.HasExited) {
            Write-Host "  WARNING: mcp-server exited (code $($mProc.ExitCode)). Check: $mLog" -ForegroundColor Red
        }
        if ($aProc.HasExited) {
            Write-Host "  WARNING: agent-service exited (code $($aProc.ExitCode)). Check: $aLog" -ForegroundColor Red
        }
    }
} finally {
    Write-Host ''
    Write-Host 'Stopping all services...'
    $eProc, $mProc, $aProc |
        Where-Object { $null -ne $_ -and -not $_.HasExited } |
        ForEach-Object { Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue }
    if (Test-Path $LibertyLog) {
        Copy-Item $LibertyLog $libertyMessages -Force -ErrorAction SilentlyContinue
    }
    Write-Host "All stopped. Logs saved to $LogsDir"
}
