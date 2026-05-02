# AGENTS.md

This file provides guidance to agents when working with code in this repository.

## Build Commands

```bash
# Backend (from agentbridge-backend/)
mvn clean install -DskipTests          # Build all modules
mvn quarkus:dev -pl enterprise-service # Run enterprise-service (port 8090)
mvn liberty:dev -pl mcp-server         # Run mcp-server (port 9080)
mvn quarkus:dev -pl agent-service      # Run agent-service (port 8080)

# Frontend (from agentbridge-frontend/dashboard/)
npm install                            # Install dependencies
npm run dev                            # Run dev server (port 5173)
npm run build                          # Production build
```

## Critical Non-Obvious Patterns

### Maven POM Files
- **XML comments cannot contain `---` (three dashes)** - Use `===` or remove decorative lines
- Child POMs inherit BOM from parent - DO NOT duplicate `<dependencyManagement>` sections
- Quarkus 3.x uses `quarkus-resteasy-reactive-jackson` NOT `quarkus-rest-jackson`

### Module Dependencies
- `scanner` module MUST be built before `mcp-server` (mcp-server depends on it)
- `enterprise-service` must be running for scanner to fetch OpenAPI spec
- All services must start in order: enterprise → mcp-server → agent-service → frontend

### Environment Configuration
- `.env` file MUST be in project root (not in subdirectories)
- `MCP_JWT_SECRET` requires base64 encoding: `openssl rand -base64 64`
- `MCP_SERVICE_TOKEN` requires hex encoding: `openssl rand -hex 32`
- watsonx credentials required: Use **watsonx.ai Studio** (not Runtime)

### Port Assignments (Non-Negotiable)
- 8090: enterprise-service (Quarkus)
- 9080: mcp-server (Liberty)
- 8080: agent-service (Quarkus)
- 5173: dashboard (Vite)

### Code Patterns
- Order entity uses `@Version` for optimistic locking - REQUIRED for cancel endpoint
- Panache active-record pattern: static finders on entity classes (not repositories)
- MCP tools discovered via OpenAPI scanning - changes require `/mcp/refresh` call
- Tool names derived from HTTP method + path: `POST /orders/{id}/cancel` → `cancelOrder`

### Testing
- Quarkus tests use `@QuarkusTest` + REST-assured
- H2 database auto-seeded from `import.sql` on startup
- Integration tests expect services running on standard ports

### IBM Bob Demo Flow
1. Add endpoint to `OrderResource.java`
2. Quarkus hot-reloads automatically (no restart)
3. Click "Refresh" in dashboard to scan new OpenAPI
4. New tool appears in Tools Panel
5. Agent can immediately use new tool via chat

## Common Gotchas

- PowerShell uses `;` not `&&` for command chaining
- Liberty takes longer to start than Quarkus (~30s vs ~5s)
- Frontend proxy configured in `vite.config.ts` - `/api` → 8080, `/mcp` → 9080
- Scanner generates tool names by singularizing resource names: `/orders` → `order`