# AgentBridge Ask Mode Rules

## Project Overview Questions

### What is AgentBridge?
AgentBridge is an IBM hackathon demo project that showcases how IBM Bob accelerates AI agent development by automatically converting Java microservice REST APIs into AI-callable tools using the Model Context Protocol (MCP).

**Key Innovation**: Add a REST endpoint → AI can immediately use it via natural language.

### What problem does it solve?
Traditional AI agent development requires:
1. Writing REST API
2. Manually creating tool definitions
3. Registering tools with AI framework
4. Keeping documentation in sync

AgentBridge automates steps 2-4 by scanning OpenAPI specs.

### Who is it for?
- **Hackathon participants**: Quick demo of AI + enterprise integration
- **Enterprise developers**: Pattern for exposing existing APIs to AI
- **IBM Bob users**: Example of accelerated development workflow

## Architecture Questions

### How does the tool discovery work?
1. Enterprise Service exposes OpenAPI spec at `/q/openapi`
2. Scanner module parses the spec
3. MCP Server caches tool definitions
4. Agent Service fetches tools on startup
5. LangChain4j registers tools with watsonx.ai
6. AI can call tools via natural language

### Why separate MCP Server?
- **Security isolation**: Separate authentication/authorization layer
- **Protocol evolution**: Can update MCP without touching AI logic
- **Independent scaling**: MCP and AI have different load patterns
- **Reusability**: Same MCP server can serve multiple AI agents

### What's the data flow?
```
User → Dashboard → Agent Service → watsonx.ai
                         ↓
                    MCP Server → Enterprise Service → Database
```

## Technology Questions

### Why Quarkus?
- **Fast startup**: ~5 seconds (critical for demos)
- **Hot reload**: Live coding without restarts
- **Native compilation**: Can build native executables
- **Standards-based**: JAX-RS, CDI, JPA

### Why Liberty for MCP Server?
- **MicroProfile support**: Full MP 6.0 compliance
- **JWT validation**: Built-in authentication
- **Enterprise features**: IBM support and tooling
- **Lightweight**: Minimal footprint

### Why watsonx.ai?
- **IBM integration**: Native IBM Cloud support
- **Granite models**: Optimized for enterprise use
- **Free tier**: Available for hackathon participants
- **LangChain4j support**: Easy integration

### Why H2 database?
- **Zero setup**: No external database required
- **Fast**: In-memory for quick demos
- **Standard SQL**: Easy to migrate to PostgreSQL/MySQL
- **Auto-seeding**: `import.sql` loads test data

## Setup Questions

### What are the prerequisites?
- **Java 21** (NOT Java 25 - Byte Buddy compatibility)
- **Maven 3.9+**
- **Node.js 18+**
- **IBM watsonx.ai account** (free tier available)
- **OpenSSL** (for generating secrets)

### How do I get watsonx credentials?
1. Go to [IBM Cloud](https://cloud.ibm.com)
2. Create watsonx.ai Studio instance (NOT Runtime)
3. Navigate to Projects → Create project
4. Get API key from IBM Cloud IAM
5. Copy Project ID from project settings

See `WATSONX_SETUP_GUIDE.md` for detailed steps.

### What ports are used?
- **8090**: enterprise-service (Quarkus)
- **9080**: mcp-server (Liberty)
- **8081**: agent-service (Quarkus) - changed from 8080 due to Apache httpd
- **5173**: dashboard (Vite)

### How do I start the services?
```bash
# Terminal 1: Enterprise Service
cd agentbridge-backend
mvn quarkus:dev -pl enterprise-service

# Terminal 2: MCP Server
mvn liberty:dev -pl mcp-server

# Terminal 3: Agent Service
mvn quarkus:dev -pl agent-service

# Terminal 4: Frontend
cd agentbridge-frontend/dashboard
npm install
npm run dev
```

## Development Questions

### How do I add a new tool?
1. Add REST endpoint to `OrderResource.java` with OpenAPI annotations
2. Quarkus hot-reloads automatically (no restart needed)
3. Click "Refresh" button in dashboard
4. New tool appears in Tools Panel
5. AI can immediately use it via chat

Example:
```java
@POST
@Path("/orders/{id}/cancel")
@Operation(summary = "Cancel an order")
public Response cancelOrder(@PathParam("id") Long id) {
    // Business logic here
}
```

### How does hot reload work?
- **Java code changes**: Quarkus recompiles and reloads automatically
- **Config changes**: Require service restart
- **Frontend changes**: Vite HMR updates instantly
- **Database schema**: Recreated on restart (H2 in-memory)

### How do I debug?
- **Java services**: Attach debugger to port 5005 (Quarkus default)
- **Frontend**: Chrome DevTools
- **API calls**: Check browser Network tab or use Swagger UI at `/q/swagger-ui`
- **Logs**: Console output shows all requests/responses

### How do I test?
```bash
# Unit tests
mvn test

# Integration tests (requires services running)
mvn verify

# Frontend tests
cd agentbridge-frontend/dashboard
npm test
```

## Troubleshooting Questions

### Java 25 Byte Buddy error?
**Problem**: `Java 25 (69) is not supported by the current version of Byte Buddy`

**Solution**: Switch to Java 21
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:PATH = "C:\Program Files\Java\jdk-21\bin;$env:PATH"
java -version  # Verify shows 21.0.x
```

### Port already in use?
**Problem**: `Port 8080 already bound`

**Solution**: 
1. Find process: `netstat -ano | findstr :8080`
2. Kill process: `taskkill /F /PID <pid>` (requires admin)
3. Or change port in `application.properties`

### watsonx 401 Unauthorized?
**Problem**: `401 Unauthorized` when calling watsonx.ai

**Solution**: Check `.env` file:
- Verify `WATSONX_API_KEY` is correct
- Verify `WATSONX_PROJECT_ID` is correct
- Ensure using **watsonx.ai Studio** (not Runtime)

### MCP 403 Forbidden?
**Problem**: `403 Forbidden` when agent calls MCP server

**Solution**: Verify `MCP_SERVICE_TOKEN` matches in:
- `agent-service/application.properties`
- `mcp-server/microprofile-config.properties`

### Tool not found?
**Problem**: AI says "I don't have a tool for that"

**Solution**:
1. Check enterprise-service is running on port 8090
2. Click "Refresh" button in dashboard
3. Verify tool appears in Tools Panel
4. Check OpenAPI spec at `http://localhost:8090/q/openapi`

### Build fails with "Module not found"?
**Problem**: `scanner` module not found when building `mcp-server`

**Solution**: Build modules in order:
```bash
cd agentbridge-backend
mvn clean install -DskipTests  # Builds all modules in correct order
```

## Demo Questions

### What should I demonstrate?
1. **Live coding**: Add new endpoint, show hot reload
2. **Tool discovery**: Click refresh, show new tool appears
3. **Natural language**: Use AI to call the new tool
4. **Audit trail**: Show tool execution in audit panel

### What's a good demo script?
```
1. Show existing tools in Tools Panel
2. Add "approve order" endpoint to OrderResource.java
3. Save file (Quarkus hot-reloads)
4. Click "Refresh" in dashboard
5. Show new "approveOrder" tool appears
6. Chat: "Approve order 2"
7. Show audit log of tool execution
8. Verify in database: order status changed to APPROVED
```

### How long does the demo take?
- **Setup**: 5 minutes (if services already running)
- **Live coding**: 2 minutes (add endpoint)
- **Tool discovery**: 30 seconds (refresh + verify)
- **AI interaction**: 1 minute (chat + show results)
- **Total**: ~10 minutes

### What if something breaks during demo?
**Backup plan**:
1. Have pre-recorded video of working demo
2. Keep services running before demo starts
3. Test the exact demo flow beforehand
4. Have `import.sql` ready to reset database

## Security Questions

### Is this production-ready?
**No** - This is a hackathon demo. For production:
- Replace demo JWT with OAuth2/OIDC
- Add user authentication
- Use PostgreSQL instead of H2
- Implement rate limiting per user
- Add comprehensive input validation
- Enable HTTPS
- Use secrets manager (not .env file)

### What security features are included?
- **Service-to-service JWT**: Agent → MCP authentication
- **PII redaction**: Sensitive data removed from logs
- **SSRF protection**: Validates external URLs
- **Input validation**: JSON schema validation
- **Audit logging**: All tool calls logged

### How is PII handled?
- **Redaction patterns**: Email, phone, SSN automatically redacted
- **Audit logs**: PII removed before logging
- **Database**: No PII redaction (demo only)
- **Production**: Implement field-level encryption

## Performance Questions

### How fast is it?
- **Chat response**: < 2 seconds (including LLM)
- **Tool execution**: < 500ms
- **OpenAPI scan**: < 1 second (cached)
- **Service startup**: 5-30 seconds

### Can it scale?
**Demo scale**: 100 concurrent users, 1000 requests/minute

**Production scale**: 
- Horizontal scaling: Run multiple instances
- Database: Replace H2 with PostgreSQL
- Caching: Redis for tool definitions
- Load balancer: Nginx or cloud LB

### What's the bottleneck?
1. **watsonx.ai API**: LLM inference time (~1-2 seconds)
2. **Database**: H2 in-memory (fast but limited)
3. **OpenAPI scanning**: Only on refresh (cached otherwise)

## Integration Questions

### Can I use a different LLM?
**Yes** - Update `application.properties`:
```properties
quarkus.langchain4j.watsonx.chat-model.model-id=ibm/granite-3-8b-instruct
# Change to: meta-llama/llama-3-70b-instruct
```

### Can I use a different database?
**Yes** - Update `application.properties`:
```properties
quarkus.datasource.db-kind=postgresql
quarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/agentbridge
```

### Can I add authentication?
**Yes** - Add Quarkus OIDC extension:
```xml
<dependency>
    <groupId>io.quarkus</groupId>
    <artifactId>quarkus-oidc</artifactId>
</dependency>
```

### Can I deploy to Kubernetes?
**Yes** - Quarkus generates Kubernetes manifests:
```bash
mvn clean package -Dquarkus.kubernetes.deploy=true
```

## Learning Questions

### Where can I learn more?
- **Quarkus**: https://quarkus.io/guides/
- **LangChain4j**: https://docs.langchain4j.dev/
- **MicroProfile**: https://microprofile.io/
- **watsonx.ai**: https://www.ibm.com/products/watsonx-ai
- **MCP Protocol**: https://modelcontextprotocol.io/

### What are the key concepts?
1. **OpenAPI**: Standard for describing REST APIs
2. **MCP**: Protocol for AI-tool communication
3. **LangChain4j**: Java framework for AI agents
4. **Panache**: Simplified JPA for Quarkus
5. **Hot Reload**: Live coding without restarts

### What should I read first?
1. `README.md` - Project overview
2. `INITIALIZATION_GUIDE.md` - Setup instructions
3. `AGENTS.md` - AI assistant guidance
4. `.bob/rules-code/agentbridge.md` - Code patterns
5. `.bob/rules-architect/agentbridge.md` - Architecture

## Contributing Questions

### How do I contribute?
1. Fork the repository
2. Create feature branch: `feature/my-feature`
3. Follow code style guidelines
4. Add tests for new features
5. Update documentation
6. Submit pull request

### What's the code style?
- **Java**: Google Java Style Guide (120 char lines)
- **TypeScript**: Prettier with default settings
- **Markdown**: One sentence per line
- **Comments**: Document business rules, not syntax

### How do I report bugs?
1. Check existing issues
2. Create new issue with:
   - Clear title
   - Steps to reproduce
   - Expected vs actual behavior
   - Environment details (Java version, OS, etc.)
   - Logs/screenshots if applicable