# IBM Bob Task List — AgentBridge Hackathon

## Overview

This file lists every IBM Bob task to run during the hackathon.
Each task entry contains:
- **File(s) to open in Bob** — navigate here before pasting the prompt
- **Bob prompt** — copy-paste directly into the Bob chat interface
- **What Bob generates** — the before/after diff to export
- **Judging criterion** — which of the 4 scoring areas this strengthens
- **Session file** — where to save the exported `.md` and screenshot

> Run tasks in order. Each one builds on the previous. The DEMO MOMENT task
> (Task 02) must be rehearsed at least twice before the presentation.

---

## TASK 01 — Scaffold Enterprise Service (Setup Evidence)

**Priority:** P0 — Must complete first
**Judging impact:** Completeness (shows Bob accelerated initial scaffold)

### File(s) to open in Bob
```
agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/
```

### Bob Prompt
```
Review the Order entity and OrderResource in this package.
Add the following improvements:
1. Add a @NamedQuery annotation on Order for finding by customerEmail efficiently
2. Add an @Index annotation on the orders table for the status column (speeds up filter queries)
3. Add a GET /orders/customer/{email} endpoint to OrderResource that returns all orders for a customer by email
4. Add full OpenAPI @Operation and @APIResponse annotations to the new endpoint
5. Add a unit test class OrderResourceTest that tests listOrders(), getOrder(), createOrder(), and the new findByCustomerEmail endpoint using Quarkus @QuarkusTest and REST-assured
```

### What Bob Generates
- Before: `Order.java` with no named queries or index
- After: `Order.java` with `@NamedQuery`, `@Index`, new finder
- New file: `OrderResource.java` with `/orders/customer/{email}` endpoint  
- New file: `OrderResourceTest.java` with 4+ test methods

### Session file
`bob_sessions/task-01-scaffold-history.md`

---

## TASK 02 — 🎯 THE DEMO MOMENT: Add Cancel Endpoint (Live on Stage)

**Priority:** P0 — The centrepiece of the demo. Rehearse 2× before presentation.
**Judging impact:** ALL 4 criteria (Completeness, Creativity, Design, Effectiveness)

This is the "money shot": Bob generates a new feature, the scanner auto-discovers it,
and the AI agent can use it — all in under 3 minutes.

### File(s) to open in Bob
```
agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/OrderResource.java
agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/Order.java
```

### Bob Prompt
```
Add a POST /orders/{id}/cancel endpoint to OrderResource.java that:
1. Looks up the order by ID — returns 404 with an error body if not found
2. Rejects cancellation if the order is already SHIPPED or DELIVERED — returns 409 Conflict with message "Cannot cancel order in status: <status>"
3. Rejects cancellation if the order is already CANCELLED — returns 409 Conflict
4. Uses the @Version field on Order for optimistic locking — wrap in a try/catch for OptimisticLockException and return 409 with message "Order was modified concurrently, please retry"
5. Sets order.status = OrderStatus.CANCELLED and persists it in a @Transactional method
6. Returns 200 OK with the updated Order entity
7. Adds full OpenAPI @Operation, @Parameter, and @APIResponse annotations (200, 404, 409)
8. Adds a corresponding test method cancelOrder_success() and cancelOrder_alreadyShipped_returns409() to OrderResourceTest
```

### What Bob Generates
- New method in `OrderResource.java`: `cancelOrder(@PathParam("id") Long id)`
- 2 new test methods in `OrderResourceTest.java`
- Before: 5 endpoints, no cancel capability
- After: 6 endpoints — the scanner discovers the new one and adds `cancelOrder` to the MCP registry

### Demo Script for This Task
1. Show the dashboard: 5 tools in the Tools panel
2. Open Bob IDE with `OrderResource.java`
3. Paste the prompt above
4. Accept Bob's diff
5. Quarkus hot-reloads in <5 seconds
6. Click "Refresh" in the dashboard → Tools panel shows `cancelOrder` (green flash)
7. Type in chat: "Cancel order 1001"
8. Show the Audit panel: cancelOrder entry with 200 success

### Session file
`bob_sessions/task-02-cancel-endpoint-history.md`

---

## TASK 03 — Wire cancelOrder into the AI Agent

**Priority:** P0 — Must run immediately after Task 02
**Judging impact:** Completeness, Effectiveness

### File(s) to open in Bob
```
agentbridge-backend/agent-service/src/main/java/com/agentbridge/agent/McpToolService.java
```

### Bob Prompt
```
The enterprise-service now has a POST /orders/{id}/cancel endpoint that is registered as the "cancelOrder" MCP tool.
Add a cancelOrder tool method to McpToolService.java:

1. Add a method cancelOrder(long id) annotated with @Tool
2. The @Tool description should be: "Cancel an order by its numeric ID. Use when the user says 'cancel', 'void', or 'remove' an order. Requires the order's numeric ID."
3. The method should call mcpServerClient.callTool() with toolName "cancelOrder" and a Map.of("id", id) parameters map
4. Use UUID.randomUUID().toString() for the X-Request-ID
5. Return formatResponse(response) like the other methods
6. Also update the AgentBridgeAssistant @SystemMessage to mention that the assistant can cancel orders
```

### What Bob Generates
- New `cancelOrder(long id)` method in `McpToolService.java`
- Updated system prompt in `AgentBridgeAssistant.java`

### Session file
`bob_sessions/task-03-cancel-tool-history.md`

---

## TASK 04 — Generate Comprehensive Unit Tests for Scanner Module

**Priority:** P1 — Strong judging evidence of test-driven quality
**Judging impact:** Completeness, Effectiveness

### File(s) to open in Bob
```
agentbridge-backend/scanner/src/main/java/com/agentbridge/scanner/McpToolGenerator.java
agentbridge-backend/scanner/src/main/java/com/agentbridge/scanner/OpenApiScanner.java
```

### Bob Prompt
```
Generate a comprehensive JUnit 5 test class McpToolGeneratorTest for the McpToolGenerator class.

The tests should cover:
1. deriveToolName("GET", "/orders", null) → "listOrders"
2. deriveToolName("GET", "/orders/{id}", null) → "getOrder"
3. deriveToolName("POST", "/orders", null) → "createOrder"
4. deriveToolName("PUT", "/orders/{id}", null) → "updateOrder"
5. deriveToolName("DELETE", "/orders/{id}", null) → "deleteOrder"
6. deriveToolName("POST", "/orders/{id}/cancel", null) → "cancelOrder"
7. deriveToolName("GET", "/customers", null) → "listCustomers"
8. deriveToolName("GET", "/customers/{id}", null) → "getCustomer"
9. singular("orders") → "order", singular("customers") → "customer", singular("categories") → "category"
10. generate() with a minimal OpenAPI object containing two paths produces exactly 2 tools
11. generate() with null paths returns an empty list (no NullPointerException)
12. generate() skips operations where the summary is null (sets "No description provided")

Use AssertJ assertions (assertThat). Add a helper method buildMinimalOpenAPI(String path, String method) that creates a valid OpenAPI model for testing.
```

### What Bob Generates
- New file: `scanner/src/test/java/com/agentbridge/scanner/McpToolGeneratorTest.java`
- ~12 test methods, all passing

### Session file
`bob_sessions/task-04-scanner-tests-history.md`

---

## TASK 05 — Harden PII Redactor with Additional Patterns

**Priority:** P1 — Directly demonstrates security depth to judges
**Judging impact:** Completeness, Effectiveness (shows enterprise-grade guardrails)

### File(s) to open in Bob
```
agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/security/PiiRedactor.java
```

### Bob Prompt
```
Improve the PiiRedactor class with these enhancements:

1. Add a credit card pattern that masks 13-16 digit card numbers (with or without hyphens/spaces): e.g. "4111 1111 1111 1111" → "****-****-****-****"
2. Add an IPv4 address pattern that masks private IP addresses (10.x.x.x, 172.16-31.x.x, 192.168.x.x) → "*.*.*.* (redacted)"
3. Add a unit test class PiiRedactorTest with the following test cases:
   a. redactEmails("alice@example.com") → starts with "a***"
   b. redactEmails("contact bob@test.org for help") masks the email
   c. redactPhoneNumbers("+1-555-0101") → "***-***-****"
   d. redactSsns("SSN: 123-45-6789") → "SSN: ***-**-****"
   e. The new credit card test: "Card: 4111-1111-1111-1111" → contains "****"
   f. redact(null) returns "" without throwing
   g. redactAndTruncate("some long text", 10) returns a string of max 10 characters ending in "..."
4. Add a @ApplicationScoped CDI scope check — ensure the bean is still application-scoped after changes
```

### What Bob Generates
- Updated `PiiRedactor.java` with 2 new pattern matchers
- New file: `mcp-server/src/test/java/com/agentbridge/mcp/security/PiiRedactorTest.java`
- 7 test methods

### Session file
`bob_sessions/task-05-pii-redactor-history.md`

---

## TASK 06 — Add Retry Logic to McpToolExecutor

**Priority:** P1 — Shows resilience engineering for demo reliability
**Judging impact:** Effectiveness, Completeness

### File(s) to open in Bob
```
agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/McpToolExecutor.java
```

### Bob Prompt
```
Improve McpToolExecutor with resilience enhancements:

1. Add a private method retryWithBackoff(Supplier<String> operation, int maxRetries) that:
   - Attempts the operation up to maxRetries times
   - Uses exponential backoff: wait 200ms, then 400ms, then 800ms between attempts
   - Only retries on IOException (network error) — NOT on BadRequestException (caller error) or NotFoundException
   - Logs each retry attempt with the attempt number and wait time
   - Throws a RuntimeException after all retries are exhausted

2. Wrap the sendRequest() call in execute() with retryWithBackoff(..., 3) so transient network errors auto-recover

3. Add a MicroProfile Config property "agentbridge.executor.max-retries" (default 3) so the retry count is configurable without redeployment

4. Add a unit test McpToolExecutorRetryTest that mocks an HttpClient to fail twice then succeed, and verifies the tool call eventually returns the correct result
```

### What Bob Generates
- Updated `McpToolExecutor.java` with retry logic and config property
- New file: `McpToolExecutorRetryTest.java`

### Session file
`bob_sessions/task-06-retry-logic-history.md`

---

## TASK 07 — Generate OpenAPI Integration Test for the Full Happy Path

**Priority:** P1 — Creates runnable proof that all 8 acceptance criteria pass
**Judging impact:** Completeness, Effectiveness

### File(s) to open in Bob
```
agentbridge-backend/enterprise-service/src/test/
agentbridge-backend/enterprise-service/src/main/resources/import.sql
```

### Bob Prompt
```
Generate an integration test class HappyPathIT.java in enterprise-service that validates all acceptance criteria:

Use @QuarkusTest and REST-assured. The test class should have @TestMethodOrder(MethodOrderer.OrderAnnotation.class) so tests run in sequence.

1. AC1_listOrders_returnsSeededData() — GET /orders returns 5 orders (from import.sql), status 200
2. AC2_createOrder_viaPostRequest() — POST /orders with a new order body returns 201 and the persisted order with an ID
3. AC3_cancelOrder_changesStatusToCancelled() — POST /orders/1001/cancel returns 200 and body.status == "CANCELLED"
4. AC3_cancelOrder_alreadyCancelled_returns409() — POST /orders/1001/cancel a second time returns 409
5. AC_getOrdersByStatus_returnsFilteredList() — GET /orders/status/PENDING returns only PENDING orders
6. AC_createAndDeleteOrder_leavesNoTrace() — POST /orders then DELETE /orders/{newId} returns 204

Add a @BeforeAll static setup that resets the test database to a known state.
Add @DisplayName annotations with the acceptance criterion numbers for clear test reports.
```

### What Bob Generates
- New file: `HappyPathIT.java` with 6 integration tests
- All 8 acceptance criteria covered in runnable form

### Session file
`bob_sessions/task-07-integration-tests-history.md`

---

## TASK 08 — Improve Dashboard ToolsPanel with Search and Sort

**Priority:** P2 — UI polish boosts Design criterion
**Judging impact:** Design, Usability

### File(s) to open in Bob
```
agentbridge-frontend/dashboard/src/components/ToolsPanel.tsx
agentbridge-frontend/dashboard/src/hooks/useTools.ts
```

### Bob Prompt
```
Improve ToolsPanel.tsx with the following UX enhancements:

1. Add a search/filter input at the top of the panel (below the header) that filters tool cards in real-time by tool name or description as the user types. The input should have placeholder "Filter tools..." and use the CSS variable --bg-elevated for background.

2. Add a sort toggle button in the header that cycles between three modes:
   - "A→Z": alphabetical by tool name
   - "Method": grouped by HTTP method (GET first, then POST, PUT, DELETE)
   - "New": newly added tools first (uses the newlyAdded set from useTools)
   
3. When the filter input is active and no tools match, show a "No tools match '<query>'" empty state instead of the generic empty state.

4. Add a tool count below the search input that shows "Showing X of Y tools" when a filter is active.

5. Keep all existing functionality (refresh button, diff highlight, loading/error states).

Use React useState for the filter query and sort mode. Do not introduce any new npm dependencies.
```

### What Bob Generates
- Updated `ToolsPanel.tsx` with search, sort, and filtered count
- Before: static list with no filtering
- After: interactive search + sort with 3 modes

### Session file
`bob_sessions/task-08-tools-panel-ux-history.md`

---

## TASK 09 — Add MCP Server Health Checks

**Priority:** P2 — Shows production-readiness
**Judging impact:** Completeness, Effectiveness

### File(s) to open in Bob
```
agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/McpToolRegistry.java
agentbridge-backend/mcp-server/src/main/liberty/config/server.xml
```

### Bob Prompt
```
Add MicroProfile Health checks to the mcp-server module:

1. Create a new class McpServerReadinessCheck.java implementing HealthCheck with @Readiness annotation that:
   - Reports DOWN if McpToolRegistry has 0 tools registered (enterprise-service not reachable)
   - Reports DOWN if the last registry refresh was more than 10 minutes ago
   - Reports UP otherwise, including in the health data: tool count, last refreshed timestamp

2. Create a new class McpServerLivenessCheck.java implementing HealthCheck with @Liveness annotation that:
   - Always reports UP if the application is running (simple liveness)
   - Includes in the health data: server uptime in seconds (use ManagementFactory.getRuntimeMXBean().getUptime())

3. Add @ApplicationScoped to both classes

4. The health endpoints will be available at:
   - GET /health/ready
   - GET /health/live
   These are provided automatically by Liberty's mpHealth-4.0 feature (already in server.xml).
```

### What Bob Generates
- New file: `McpServerReadinessCheck.java`
- New file: `McpServerLivenessCheck.java`

### Session file
`bob_sessions/task-09-health-checks-history.md`

---

## TASK 10 — Refactor ChatPanel with Message Export Feature

**Priority:** P2 — Demo polish; shows AI output is exportable
**Judging impact:** Design, Usability

### File(s) to open in Bob
```
agentbridge-frontend/dashboard/src/components/ChatPanel.tsx
```

### Bob Prompt
```
Add two polish features to ChatPanel.tsx:

1. Copy-to-clipboard button on each assistant message:
   - Show a small "Copy" button that appears on hover over an assistant bubble
   - On click: copy the message content to clipboard using navigator.clipboard.writeText()
   - Change button text to "Copied!" for 1.5 seconds after success
   - Style: use the existing .btn-ghost class, very small (font-size 0.6875rem)

2. Export conversation button in the panel header:
   - Add an "Export" button next to the existing "Clear" button
   - On click: generates a plain text file with the full conversation history (one line per message, format: "[HH:MM:SS] User: ..." or "[HH:MM:SS] Agent: ...")
   - Uses URL.createObjectURL(new Blob([text], {type: 'text/plain'})) and a temporary <a> download link
   - Filename: "agentbridge-chat-YYYY-MM-DD.txt"

Use React useRef and useState only. No new dependencies.
```

### What Bob Generates
- Updated `ChatPanel.tsx` with copy-per-message and export-conversation features
- Before: no copy/export capability
- After: each message has a hover copy button; header has an Export button

### Session file
`bob_sessions/task-10-chat-export-history.md`

---

## Summary Table

| # | Task | Files Changed | Judging Impact | Priority |
|---|------|---------------|----------------|----------|
| 01 | Scaffold enterprise service enhancements | Order.java, OrderResource.java, OrderResourceTest.java | Completeness | P0 |
| 02 | **🎯 ADD CANCEL ENDPOINT (LIVE DEMO)** | OrderResource.java, OrderResourceTest.java | ALL 4 | P0 |
| 03 | Wire cancelOrder into AI agent | McpToolService.java, AgentBridgeAssistant.java | Completeness | P0 |
| 04 | Unit tests for scanner module | McpToolGeneratorTest.java | Completeness | P1 |
| 05 | Harden PII redactor + tests | PiiRedactor.java, PiiRedactorTest.java | Effectiveness | P1 |
| 06 | Add retry logic to executor | McpToolExecutor.java, McpToolExecutorRetryTest.java | Effectiveness | P1 |
| 07 | Integration tests for happy path | HappyPathIT.java | Completeness | P1 |
| 08 | Search + sort in Tools panel | ToolsPanel.tsx | Design | P2 |
| 09 | MicroProfile health checks | McpServerReadinessCheck.java, McpServerLivenessCheck.java | Completeness | P2 |
| 10 | Chat export + copy | ChatPanel.tsx | Design | P2 |

**Total: 10 Bob sessions** — comfortably above the 5-session minimum for judging evidence.

---

## Evidence Collection Checklist

For each completed task:
- [ ] Take a screenshot of the task session consumption summary in Bob IDE
- [ ] Click "Export task history" → save the `.md` file
- [ ] Upload both to `bob_sessions/` using the naming convention in `bob_sessions/README.md`
- [ ] Record the before/after diff in the corresponding `prompts/0X-*/` subfolder
