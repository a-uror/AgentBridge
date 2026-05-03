# Reset Database Script
# Deletes the persistent H2 database and restarts enterprise-service to reload seed data

Write-Host "=== AgentBridge Database Reset ===" -ForegroundColor Cyan
Write-Host ""

# Check if enterprise-service is running
$enterpriseProcess = Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object {$_.Path -like "*enterprise-service*"}

if ($enterpriseProcess) {
    Write-Host "⚠️  Enterprise service is running. Please stop it first (Ctrl+C in its terminal)." -ForegroundColor Yellow
    Write-Host "Press any key once you've stopped it..."
    $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
}

# Delete the database
$dbPath = "agentbridge-backend/enterprise-service/data"
if (Test-Path $dbPath) {
    Write-Host "🗑️  Deleting database at $dbPath..." -ForegroundColor Yellow
    Remove-Item -Recurse -Force $dbPath -ErrorAction SilentlyContinue
    Write-Host "✅ Database deleted" -ForegroundColor Green
} else {
    Write-Host "ℹ️  No database found at $dbPath (this is fine for first run)" -ForegroundColor Cyan
}

Write-Host ""
Write-Host "=== Next Steps ===" -ForegroundColor Cyan
Write-Host "1. Start enterprise-service:"
Write-Host "   cd agentbridge-backend/enterprise-service" -ForegroundColor White
Write-Host "   mvn quarkus:dev" -ForegroundColor White
Write-Host ""
Write-Host "2. The database will be recreated with fresh seed data from import.sql"
Write-Host ""
Write-Host "3. Verify data consistency:"
Write-Host "   - List customers: should see Hans Matere, Sarah Odhiambo, etc."
Write-Host "   - List orders: should see orders from the same customers"
Write-Host ""

# Made with Bob
