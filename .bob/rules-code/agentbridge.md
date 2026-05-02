# AgentBridge Code Mode Rules

## Build Commands

```bash
# Backend (from agentbridge-backend/)
mvn clean install -DskipTests          # Build all modules
mvn quarkus:dev -pl enterprise-service # Run enterprise-service (port 8090)
mvn liberty:dev -pl mcp-server         # Run mcp-server (port 9080)
mvn quarkus:dev -pl agent-service      # Run agent-service (port 8081)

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

### Java Version Requirements
- **Java 21 REQUIRED** - Quarkus 3.8.4 with Byte Buddy does not support Java 25
- Check version: `java -version` must show "21.0.x"
- Set for session: `$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"; $env:PATH = "C:\Program Files\Java\jdk-21\bin;$env:PATH"`

### Environment Configuration
- `.env` file MUST be in project root (not in subdirectories)
- `MCP_JWT_SECRET` requires base64 encoding: `openssl rand -base64 64`
- `MCP_SERVICE_TOKEN` requires hex encoding: `openssl rand -hex 32`
- watsonx credentials required: Use **watsonx.ai Studio** (not Runtime)

### Port Assignments (Non-Negotiable)
- 8090: enterprise-service (Quarkus)
- 9080: mcp-server (Liberty)
- 8081: agent-service (Quarkus) - changed from 8080 due to Apache httpd conflict
- 5173: dashboard (Vite)

### Code Patterns
- **Panache Active Record**: Use static finders on entity classes, NOT separate repositories
- **Optimistic Locking**: Order entity uses `@Version` - REQUIRED for cancel endpoint
- **MCP Tool Discovery**: Tools discovered via OpenAPI scanning - changes require `/mcp/refresh` call
- **Tool Naming**: Derived from HTTP method + path: `POST /orders/{id}/cancel` → `cancelOrder`

### REST API Design
- Use action-specific endpoints (`/cancel`, `/approve`) instead of generic CRUD
- Every endpoint MUST have OpenAPI annotations for MCP tool generation
- Keep path parameters minimal (1-2 max) for simpler tool interfaces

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

- **PowerShell**: Uses `;` not `&&` for command chaining
- **Liberty Startup**: Takes longer than Quarkus (~30s vs ~5s)
- **Frontend Proxy**: Configured in `vite.config.ts` - `/api` → 8081, `/mcp` → 9080
- **Scanner Tool Names**: Generates by singularizing resource names: `/orders` → `order`
- **Hot Reload**: Works for Java code, NOT for `application.properties` changes

## File Editing Guidelines

### When to Use Each Tool
- **apply_diff**: For targeted changes to existing code (preferred for modifications)
- **write_to_file**: For new files or complete rewrites only
- **insert_content**: For adding new lines at specific positions

### Code Style
- Use Google Java Style Guide (120 char line length)
- Always include OpenAPI annotations on REST endpoints
- Document business rules in comments, not obvious code behavior
- Use meaningful variable names that reflect business domain

## Error Handling

### Common Build Errors
1. **Java 25 Byte Buddy Error**: Switch to Java 21
2. **Port Already in Use**: Check with `netstat -ano | findstr :PORT`, kill process or change port
3. **Module Not Found**: Build `scanner` module first
4. **POM Parse Error**: Check for `---` in XML comments

### Runtime Errors
1. **watsonx 401 Unauthorized**: Check API key and project ID in `.env`
2. **MCP 403 Forbidden**: Verify `MCP_SERVICE_TOKEN` matches in both services
3. **Tool Not Found**: Run `/mcp/refresh` to rescan OpenAPI spec

## Security Checklist

- [ ] All secrets in `.env`, never in code
- [ ] PII redaction enabled in audit logs
- [ ] SSRF protection validates external URLs
- [ ] Service-to-service auth headers present
- [ ] Input validation on all endpoints

## Performance Optimization

- Cache tool definitions (they rarely change)
- Use projections for list endpoints (don't fetch full entities)
- Enable SQL logging only in dev mode
- Use `@Version` for optimistic locking on updates