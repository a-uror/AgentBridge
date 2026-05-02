# AgentBridge Troubleshooting Skill

## Skill: Diagnose and Fix Common AgentBridge Issues

### Skill Description
This skill enables IBM Bob to quickly diagnose and resolve common issues in the AgentBridge project by recognizing error patterns and applying known solutions.

---

## Error Pattern Recognition

### Pattern 1: Java Version Incompatibility
**Symptoms**:
- Error message contains: `Java 25 (69) is not supported`
- Error message contains: `Byte Buddy`
- Build fails during Hibernate enhancement

**Diagnosis Steps**:
1. Check Java version: `java -version`
2. Look for "25.0.x" in output

**Solution**:
```powershell
# Set Java 21 for current session
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:PATH = "C:\Program Files\Java\jdk-21\bin;$env:PATH"
java -version  # Verify
```

**Prevention**: Document Java 21 requirement in README

---

### Pattern 2: Port Conflict
**Symptoms**:
- Error message contains: `Port already bound`
- Error message contains: `Address already in use`
- Service fails to start

**Diagnosis Steps**:
1. Identify port from error message
2. Find process using port: `netstat -ano | findstr :<port>`
3. Identify process: `tasklist | findstr <PID>`

**Solution Options**:
```powershell
# Option 1: Kill process (requires admin)
taskkill /F /PID <pid>

# Option 2: Change service port
# Edit application.properties:
quarkus.http.port=<new_port>
```

**Prevention**: Document standard port assignments

---

### Pattern 3: Maven Module Dependency
**Symptoms**:
- Error message contains: `Could not resolve dependencies`
- Error mentions `scanner` module
- Build fails on `mcp-server`

**Diagnosis Steps**:
1. Check if `scanner` module is built
2. Verify `scanner/target/` directory exists

**Solution**:
```bash
# Build all modules in correct order
cd agentbridge-backend
mvn clean install -DskipTests
```

**Prevention**: Always build from parent POM first

---

### Pattern 4: watsonx Authentication
**Symptoms**:
- Error code: `401 Unauthorized`
- Error message contains: `watsonx` or `ml.cloud.ibm.com`
- Agent service fails to start or chat fails

**Diagnosis Steps**:
1. Check `.env` file exists in project root
2. Verify `WATSONX_API_KEY` is set
3. Verify `WATSONX_PROJECT_ID` is set
4. Check if using Studio (not Runtime)

**Solution**:
```bash
# Verify credentials
cat .env | grep WATSONX

# Test API key
curl -H "Authorization: Bearer $WATSONX_API_KEY" \
  https://us-south.ml.cloud.ibm.com/ml/v1/deployments
```

**Prevention**: Use `.env.example` as template

---

### Pattern 5: MCP Service Token Mismatch
**Symptoms**:
- Error code: `403 Forbidden`
- Error when agent calls MCP server
- Audit log shows authentication failure

**Diagnosis Steps**:
1. Check `MCP_SERVICE_TOKEN` in `.env`
2. Check token in `agent-service/application.properties`
3. Check token in `mcp-server/microprofile-config.properties`

**Solution**:
```bash
# Regenerate token
openssl rand -hex 32

# Update in all locations:
# 1. .env
# 2. agent-service config
# 3. mcp-server config
```

**Prevention**: Use environment variable references

---

### Pattern 6: Tool Not Found
**Symptoms**:
- AI responds: "I don't have a tool for that"
- Tool missing from Tools Panel
- OpenAPI scan didn't detect endpoint

**Diagnosis Steps**:
1. Verify enterprise-service is running on port 8090
2. Check OpenAPI spec: `http://localhost:8090/q/openapi`
3. Verify endpoint has OpenAPI annotations
4. Check MCP server logs for scan errors

**Solution**:
```java
// Add OpenAPI annotations to endpoint
@Operation(summary = "Cancel an order")
@APIResponse(responseCode = "200", description = "Success")
@POST
@Path("/orders/{id}/cancel")
public Response cancelOrder(@PathParam("id") Long id) { }
```

Then click "Refresh" in dashboard.

**Prevention**: Always add OpenAPI annotations to new endpoints

---

### Pattern 7: Maven POM XML Error
**Symptoms**:
- Error message contains: `Non-parseable POM`
- Error mentions XML syntax
- Build fails immediately

**Diagnosis Steps**:
1. Check for `---` (three dashes) in XML comments
2. Look for unclosed tags
3. Verify XML structure

**Solution**:
```xml
<!-- ❌ WRONG: Three dashes not allowed -->
<!-- ─────────────────────────────── -->

<!-- ✅ CORRECT: Use equals or remove -->
<!-- =============================== -->
```

**Prevention**: Use XML-safe comment decorations

---

### Pattern 8: Quarkus Hot Reload Not Working
**Symptoms**:
- Code changes not reflected
- Need to restart service manually
- "Recompiling" message not appearing

**Diagnosis Steps**:
1. Check if running in dev mode: `mvn quarkus:dev`
2. Verify file is in `src/main/java/`
3. Check for compilation errors in console

**Solution**:
```bash
# Restart in dev mode
mvn quarkus:dev -pl <module-name>

# Force recompilation
# Press 's' in terminal running quarkus:dev
```

**Prevention**: Always use `quarkus:dev` for development

---

### Pattern 9: Frontend Proxy Not Working
**Symptoms**:
- API calls fail with CORS error
- 404 on `/api/` or `/mcp/` paths
- Network tab shows wrong URL

**Diagnosis Steps**:
1. Check `vite.config.ts` proxy configuration
2. Verify backend services are running
3. Check browser console for errors

**Solution**:
```typescript
// vite.config.ts
proxy: {
  '/api': {
    target: 'http://localhost:8081',  // agent-service
    changeOrigin: true,
  },
  '/mcp': {
    target: 'http://localhost:9080',  // mcp-server
    changeOrigin: true,
  },
}
```

**Prevention**: Update proxy when backend ports change

---

### Pattern 10: Database Schema Mismatch
**Symptoms**:
- Error message contains: `Table not found`
- Error message contains: `Column not found`
- JPA/Hibernate errors on startup

**Diagnosis Steps**:
1. Check if H2 database is in-memory
2. Verify `import.sql` syntax
3. Check entity class annotations

**Solution**:
```properties
# Force schema recreation
quarkus.hibernate-orm.database.generation=drop-and-create

# Check import.sql for syntax errors
# Restart service to recreate schema
```

**Prevention**: Use `drop-and-create` in dev mode

---

## Diagnostic Workflow

### Step 1: Identify Error Category
- **Build Error**: Maven, compilation, dependencies
- **Runtime Error**: Service startup, configuration
- **Integration Error**: Service-to-service communication
- **User Error**: Chat, tool execution, UI

### Step 2: Gather Context
```bash
# Check Java version
java -version

# Check running services
netstat -ano | findstr "8090 9080 8081 5173"

# Check environment variables
cat .env

# Check logs
# Look at terminal output for each service
```

### Step 3: Apply Solution
1. Match error to pattern above
2. Follow diagnosis steps
3. Apply solution
4. Verify fix
5. Document if new pattern

### Step 4: Prevent Recurrence
- Update documentation
- Add to AGENTS.md if non-obvious
- Create test case if applicable
- Update setup scripts

---

## Quick Reference Commands

### Health Checks
```bash
# Check if services are running
curl http://localhost:8090/q/health
curl http://localhost:9080/health
curl http://localhost:8081/q/health
curl http://localhost:5173

# Check OpenAPI spec
curl http://localhost:8090/q/openapi

# Check MCP tools
curl http://localhost:9080/mcp/tools
```

### Log Analysis
```bash
# Search for errors in logs
# (Look at terminal output)

# Common error keywords:
# - "Exception"
# - "Error"
# - "Failed"
# - "Unable"
# - "Unauthorized"
# - "Forbidden"
```

### Service Restart
```bash
# Stop service: Ctrl+C in terminal

# Restart enterprise-service
cd agentbridge-backend
mvn quarkus:dev -pl enterprise-service

# Restart mcp-server
mvn liberty:dev -pl mcp-server

# Restart agent-service
mvn quarkus:dev -pl agent-service

# Restart frontend
cd agentbridge-frontend/dashboard
npm run dev
```

---

## Skill Usage Examples

### Example 1: User Reports "Service Won't Start"
```
Bob: Let me check what's happening. Can you share the error message?

User: [Pastes error with "Port 8080 already bound"]

Bob: I see the issue - port 8080 is already in use. Let me check what's using it.
     Run this command: netstat -ano | findstr :8080
     
User: [Shows Apache httpd on PID 6260]

Bob: Apache is using port 8080. Since we can't easily stop it, I'll change 
     agent-service to use port 8081 instead. I'll update the configuration now.
     
[Bob updates application.properties and vite.config.ts]

Bob: Done! Now restart agent-service and it should work on port 8081.
```

### Example 2: User Reports "AI Can't Find Tool"
```
Bob: Let me diagnose this. First, is enterprise-service running?

User: Yes, it's running.

Bob: Good. Let me check if the tool is in the OpenAPI spec.
     Can you open: http://localhost:8090/q/openapi
     
User: [Opens spec, tool is there]

Bob: The tool exists in the spec. Did you click "Refresh" in the dashboard
     after adding the endpoint?
     
User: Oh! No, I didn't.

Bob: That's the issue. Click the "Refresh" button in the Tools Panel.
     This rescans the OpenAPI spec and updates the available tools.
     
User: [Clicks refresh] It works now!

Bob: Perfect! Remember: after adding new endpoints, always click Refresh
     to make them available to the AI.
```

---

## Skill Maintenance

### When to Update This Skill
- New error pattern discovered
- Solution changes due to version updates
- New diagnostic tool available
- User reports recurring issue

### How to Update
1. Add new pattern section
2. Include symptoms, diagnosis, solution
3. Add to quick reference if needed
4. Update examples if applicable

### Testing the Skill
1. Intentionally create each error
2. Follow diagnostic steps
3. Verify solution works
4. Update if steps are incorrect