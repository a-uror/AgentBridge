# Agent Service Test Plan

## Overview
This document provides a comprehensive testing strategy for the AgentBridge agent-service, including manual tests, automated test scenarios, and integration test procedures.

## Service Status Check

### Quick Health Check
```powershell
# Test agent-service health endpoint
Invoke-WebRequest -Uri http://localhost:8081/api/health -Method GET | Select-Object StatusCode, Content

# Expected Response:
# StatusCode: 200
# Content: {"status":"UP","service":"agent-service","version":"1.0.0-SNAPSHOT"}
```

### Verify All Services Running
```powershell
# Check all required ports
netstat -ano | findstr ":8081 :8090 :9080"

# Expected output:
# TCP    127.0.0.1:8081    ... LISTENING    (agent-service)
# TCP    127.0.0.1:8090    ... LISTENING    (enterprise-service)
# TCP    127.0.0.1:9080    ... LISTENING    (mcp-server)
```

## Test Scenarios

### 1. Health Endpoint Test (Standalone)
**Prerequisites:** Only agent-service needs to be running

```powershell
# Test 1: Basic health check
$response = Invoke-WebRequest -Uri http://localhost:8081/api/health -Method GET
Write-Host "Status: $($response.StatusCode)"
Write-Host "Body: $($response.Content)"

# Expected:
# Status: 200
# Body: {"status":"UP","service":"agent-service","version":"1.0.0-SNAPSHOT"}
```

**✅ Pass Criteria:**
- HTTP 200 status code
- JSON response with `status: "UP"`
- Service name and version present

---

### 2. Chat Endpoint - Simple Query
**Prerequisites:** All three services must be running

```powershell
# Test 2: Simple greeting
$body = @{
    message = "Hello, who are you?"
    sessionId = "test-session-001"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

Write-Host "Reply: $($response.reply)"
Write-Host "Processing Time: $($response.processingTimeMs)ms"
```

**✅ Pass Criteria:**
- HTTP 200 status code
- Response contains `reply` field with agent introduction
- `processingTimeMs` is present and reasonable (< 10000ms)
- No error messages in response

---

### 3. Chat Endpoint - List Orders
**Prerequisites:** All three services running + H2 database seeded

```powershell
# Test 3: List all orders
$body = @{
    message = "Show me all orders"
    sessionId = "test-session-002"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

Write-Host "Reply: $($response.reply)"
```

**✅ Pass Criteria:**
- HTTP 200 status code
- Response mentions order IDs (1001, 1002, 1003 from import.sql)
- Response includes order details (customer names, amounts, statuses)
- Agent uses `listOrders` MCP tool (check mcp-server logs)

---

### 4. Chat Endpoint - Create Order
**Prerequisites:** All three services running

```powershell
# Test 4: Create a new order
$body = @{
    message = "Create an order for 5 Premium Widgets at $99.99 for customer Alice Smith"
    sessionId = "test-session-003"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

Write-Host "Reply: $($response.reply)"
```

**✅ Pass Criteria:**
- HTTP 200 status code
- Response confirms order creation with new order ID
- Response includes order details (quantity, price, customer)
- Agent uses `createOrder` MCP tool
- New order persisted in H2 database

---

### 5. Chat Endpoint - Cancel Order
**Prerequisites:** All three services running + order 1001 exists

```powershell
# Test 5: Cancel an existing order
$body = @{
    message = "Cancel order 1001"
    sessionId = "test-session-004"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

Write-Host "Reply: $($response.reply)"
```

**✅ Pass Criteria:**
- HTTP 200 status code
- Response confirms cancellation
- Order 1001 status changed to CANCELLED in database
- Agent uses `cancelOrder` MCP tool
- Audit log shows the cancellation event

---

### 6. Chat Endpoint - Error Handling
**Prerequisites:** All three services running

```powershell
# Test 6a: Invalid order ID
$body = @{
    message = "Cancel order 99999"
    sessionId = "test-session-005"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

Write-Host "Reply: $($response.reply)"

# Test 6b: Malformed request
$body = @{
    message = ""
    sessionId = "test-session-006"
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
        -Method POST `
        -ContentType "application/json" `
        -Body $body
} catch {
    Write-Host "Error: $($_.Exception.Message)"
}
```

**✅ Pass Criteria:**
- Test 6a: Agent gracefully handles non-existent order
- Test 6b: HTTP 400 or 500 with error message
- No service crashes or unhandled exceptions

---

### 7. Session Management
**Prerequisites:** All three services running

```powershell
# Test 7: Verify session isolation
$session1 = "test-session-007"
$session2 = "test-session-008"

# Session 1: Ask about orders
$body1 = @{
    message = "What orders do we have?"
    sessionId = $session1
} | ConvertTo-Json

$response1 = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body1

# Session 2: Different context
$body2 = @{
    message = "What orders do we have?"
    sessionId = $session2
} | ConvertTo-Json

$response2 = Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body2

Write-Host "Session 1 Reply: $($response1.reply)"
Write-Host "Session 2 Reply: $($response2.reply)"
```

**✅ Pass Criteria:**
- Both sessions receive responses
- Sessions maintain independent conversation history
- No cross-contamination between sessions

---

## Integration Tests

### Full System Integration Test
```powershell
# Run all services in order
cd agentbridge-backend

# Terminal 1: Start enterprise-service
mvn quarkus:dev -pl enterprise-service

# Terminal 2: Start mcp-server (wait for enterprise-service)
mvn liberty:dev -pl mcp-server

# Terminal 3: Start agent-service (wait for mcp-server)
mvn quarkus:dev -pl agent-service

# Terminal 4: Run integration test suite
cd agent-service
mvn test -Dtest=OrderToolsTest
```

**✅ Pass Criteria:**
- All services start without errors
- Integration tests pass
- No connection errors in logs

---

## Performance Tests

### Response Time Benchmarks
```powershell
# Test response times for different operations
$operations = @(
    @{name="Health Check"; message=""; endpoint="/api/health"; method="GET"},
    @{name="Simple Query"; message="Hello"; endpoint="/api/chat"; method="POST"},
    @{name="List Orders"; message="Show all orders"; endpoint="/api/chat"; method="POST"},
    @{name="Create Order"; message="Create order for 1 Widget at $10 for Bob"; endpoint="/api/chat"; method="POST"}
)

foreach ($op in $operations) {
    $start = Get-Date
    
    if ($op.method -eq "GET") {
        Invoke-WebRequest -Uri "http://localhost:8081$($op.endpoint)" -Method GET | Out-Null
    } else {
        $body = @{message=$op.message; sessionId="perf-test"} | ConvertTo-Json
        Invoke-RestMethod -Uri "http://localhost:8081$($op.endpoint)" `
            -Method POST -ContentType "application/json" -Body $body | Out-Null
    }
    
    $elapsed = (Get-Date) - $start
    Write-Host "$($op.name): $($elapsed.TotalMilliseconds)ms"
}
```

**✅ Pass Criteria:**
- Health check: < 100ms
- Simple query: < 5000ms
- List orders: < 5000ms
- Create order: < 7000ms

---

## Automated Test Execution

### Run Unit Tests
```bash
cd agentbridge-backend/agent-service
mvn test
```

**Expected Output:**
```
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Run Integration Tests
```bash
cd agentbridge-backend/agent-service
mvn verify -Pintegration-tests
```

---

## Troubleshooting Guide

### Issue: Health endpoint returns 404
**Solution:**
```powershell
# Check if agent-service is running
netstat -ano | findstr :8081

# If not running, start it
cd agentbridge-backend
mvn quarkus:dev -pl agent-service
```

### Issue: Chat endpoint returns 500 "MCP server unavailable"
**Solution:**
```powershell
# Check if mcp-server is running
netstat -ano | findstr :9080

# Check agent-service logs for connection errors
# Verify MCP_SERVICE_TOKEN in .env matches between services
```

### Issue: Chat endpoint returns "No tools available"
**Solution:**
```powershell
# Refresh MCP tool registry
Invoke-RestMethod -Uri http://localhost:9080/mcp/refresh `
    -Method POST `
    -Headers @{Authorization="Bearer $env:MCP_SERVICE_TOKEN"}

# Verify enterprise-service is running
netstat -ano | findstr :8090
```

### Issue: Slow response times (> 10 seconds)
**Possible Causes:**
1. watsonx API key invalid or rate-limited
2. Network latency to watsonx.ai
3. Large conversation history in session

**Solution:**
```powershell
# Check watsonx credentials in .env
Get-Content .env | Select-String "WATSONX"

# Test with new session ID to clear history
$body = @{message="test"; sessionId=[guid]::NewGuid().ToString()} | ConvertTo-Json
```

---

## Test Data

### Sample Orders (from import.sql)
```sql
-- Order 1001: Alice Smith, PENDING, $299.97
-- Order 1002: Bob Johnson, SHIPPED, $149.99
-- Order 1003: Carol White, DELIVERED, $499.95
```

### Sample Customers
```sql
-- Customer 1: Alice Smith, alice@example.com
-- Customer 2: Bob Johnson, bob@example.com
-- Customer 3: Carol White, carol@example.com
```

---

## Continuous Integration

### GitHub Actions Workflow (Example)
```yaml
name: Agent Service Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '21'
      - name: Build and Test
        run: |
          cd agentbridge-backend
          mvn clean install -DskipTests
          mvn test -pl agent-service
```

---

## Test Coverage Goals

- **Unit Tests:** > 80% code coverage
- **Integration Tests:** All critical paths covered
- **E2E Tests:** Happy path + error scenarios
- **Performance Tests:** Response time baselines established

---

## Notes

1. **Audit Logging:** The audit logging code in `McpToolsResource.java` (line 208) is already correctly implemented. The AuditPanel SSE stream will only show events when the mcp-server is running and processing tool calls.

2. **Service Dependencies:** The agent-service depends on mcp-server, which depends on enterprise-service. Always start services in this order: enterprise → mcp → agent.

3. **Hot Reload:** Quarkus services (enterprise-service, agent-service) support hot reload. Liberty (mcp-server) requires restart for code changes.

4. **Test Isolation:** Use unique session IDs for each test to avoid conversation history interference.

5. **Rate Limiting:** MCP server limits to 100 requests/minute per JWT subject. Use different tokens or wait between tests if hitting limits.