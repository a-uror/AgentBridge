# AGENTS.md

This file provides guidance to agents when working with code in this repository.

## Hidden Architectural Constraints

### Build Dependencies
- scanner MUST build before mcp-server (undocumented compile dependency)
- enterprise-service and agent-service use DIFFERENT Quarkus versions (3.9.5 vs 3.15.2)

### Runtime Constraints
- Bob can only modify enterprise-service/src (sandbox enforced at runtime, not compile-time)
- Service-to-service calls use different auth mechanisms (Bearer JWT vs X-Service-Token)

### Non-Obvious Scalability Constraints
- watsonx cold-start can take 15-30s (timeout set to 60s, not 10s default)
- Liberty startup ~30s vs Quarkus ~5s (6x slower, impacts deployment strategy)
- H2 in-memory DB resets on restart (stateless by design, not a bug)

### Extension Points
- New tools auto-register via OpenAPI scanning (no manual wiring required)
- Bob can generate new endpoints at runtime (enterprise-service only, not agent-service)
- MCP server validates all backend URLs against allowlist (security vs flexibility tradeoff)

## Critical Non-Obvious Patterns

### Port Configuration
- agent-service runs on **8081** (NOT 8080) - changed due to Apache httpd conflict on Windows
- Update [`vite.config.ts`](../../agentbridge-frontend/dashboard/vite.config.ts:22) proxy if port changes

### Maven Build Gotchas
- **XML comments cannot contain `---`** (three dashes) - Maven parser fails
- [`scanner`](../../agentbridge-backend/scanner/) module MUST build before [`mcp-server`](../../agentbridge-backend/mcp-server/) (hidden dependency)
- Child POMs inherit BOM from parent - DO NOT duplicate `<dependencyManagement>` sections
- enterprise-service uses Quarkus 3.9.5, agent-service uses 3.15.2 (intentional version mismatch)

### Quarkus 3.x Specifics
- Use `quarkus-rest-jackson` NOT `quarkus-resteasy-reactive-jackson` (naming changed in 3.9+)
- LangChain4j 0.26.1 uses `max-tokens` NOT `max-new-tokens` (API breaking change)
- Hot reload works for Java code, NOT for [`application.properties`](../../agentbridge-backend/agent-service/src/main/resources/application.properties:1) changes
- Default watsonx timeout (10s) too aggressive - set to 60s for cold-start completions

### Database Patterns
- H2 table name is `Orders` not `Order` (SQL reserved word workaround)
- [`@Version`](../../agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/entity/Order.java:45) field REQUIRED on Order entity (optimistic locking for cancel endpoint)
- Panache uses static finders on entity classes (NOT separate repositories)

### Testing
- Integration tests require `-Dintegration.tests=true` flag (see [`@EnabledIfSystemProperty`](../../agentbridge-backend/scanner/src/test/java/com/agentbridge/scanner/ScannerIntegrationTest.java:17))
- Unit tests use reflection to inject mocks (see [`OrderToolsTest.inject()`](../../agentbridge-backend/agent-service/src/test/java/com/agentbridge/agent/OrderToolsTest.java:172))
- Run single test: `mvn test -pl agent-service -Dtest=OrderToolsTest#listOrdersCallsMcpServer`

### Liberty WAR Deployment
- **MUST have [`beans.xml`](../../agentbridge-backend/mcp-server/src/main/webapp/WEB-INF/beans.xml:1)** in WEB-INF/ or deployment fails with "headRegion must not be null"
- Liberty takes ~30 seconds to start (vs Quarkus ~5 seconds)

### Bob Sandbox Security
- Bob validates action BEFORE calling API (see [`BobSandbox.validateAction()`](../../agentbridge-backend/agent-service/src/main/java/com/agentbridge/agent/bob/BobSandbox.java:61))
- Allowed actions: `create`, `update`, `remove`, `fix`, `test`, `refactor` (case-insensitive)
- Sandbox root defaults to `enterprise-service/src` (configurable via `PROJECT_ROOT` env var)

### Service-to-Service Auth
- MCP server expects `Authorization: Bearer <token>` header from agent-service
- enterprise-service expects `X-Service-Token` header from mcp-server
- Both default to `demo-service-token` for dev (override with `MCP_SERVICE_TOKEN` env var)

### Frontend Specifics
- Vite proxy at [`vite.config.ts:22`](../../agentbridge-frontend/dashboard/vite.config.ts:22) routes `/api` to 8081, `/mcp` to 9080
- Chat history persists in localStorage via [`useChat`](../../agentbridge-frontend/dashboard/src/hooks/useChat.ts) hook
- Session ID generated per-tab in [`useSessionId`](../../agentbridge-frontend/dashboard/src/hooks/useSessionId.ts) for agent memory isolation