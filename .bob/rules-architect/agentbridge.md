# AgentBridge Architect Mode Rules

## System Architecture

### Service Architecture
```
┌─────────────────┐
│  dashboard   │ (React + Vite, port 5173)
│   (Frontend)    │
└────────┬────────┘
         │ HTTP
         ▼
┌─────────────────┐
│ agent-service   │ (Quarkus, port 8081)
│  (AI Orchestr.) │ ◄─── IBM watsonx.ai (Granite 3 8B)
└────────┬────────┘
         │ REST + JWT
         ▼
┌─────────────────┐
│  mcp-server     │ (Liberty, port 9080)
│ (MCP Protocol)  │ ◄─── OpenAPI Scanner
└────────┬────────┘
         │ HTTP
         ▼
┌─────────────────┐
│enterprise-svc   │ (Quarkus, port 8090)
│ (Business Logic)│ ◄─── H2 Database (in-memory)
└─────────────────┘
```

### Data Flow
1. **User** → Dashboard UI (chat message)
2. **Dashboard** → Agent Service (`POST /api/chat`)
3. **Agent Service** → watsonx.ai (LLM inference)
4. **watsonx.ai** → Agent Service (tool call decision)
5. **Agent Service** → MCP Server (`POST /mcp/tools/call`)
6. **MCP Server** → Enterprise Service (execute business logic)
7. **Enterprise Service** → H2 Database (CRUD operations)
8. **Response flows back** through the chain

## Design Principles

### 1. Separation of Concerns
- **Frontend**: User interface only, no business logic
- **Agent Service**: AI orchestration, no direct business logic
- **MCP Server**: Protocol translation, security enforcement
- **Enterprise Service**: Business logic, data persistence

### 2. Security Layers
```
Layer 1: Frontend CORS (dashboard)
Layer 2: Service-to-service JWT (agent → mcp)
Layer 3: Backend validation (mcp → enterprise)
Layer 4: Input sanitization (all services)
Layer 5: PII redaction (audit logs)
```

### 3. Scalability Considerations
- **Stateless Services**: All services are stateless (except in-memory cache)
- **Horizontal Scaling**: Can run multiple instances behind load balancer
- **Database**: H2 for demo, replace with PostgreSQL/MySQL for production
- **Caching**: Tool definitions cached to reduce OpenAPI scanning

### 4. Observability
- **Health Checks**: Liveness and readiness probes on all services
- **Audit Logging**: All AI agent actions logged with PII redaction
- **Metrics**: Quarkus Micrometer integration (ready for Prometheus)
- **Tracing**: Request IDs propagated through service chain

## Technology Choices

### Why Quarkus?
- **Fast Startup**: ~5 seconds (critical for demos)
- **Hot Reload**: Live coding without restarts
- **Native Image**: Can compile to native executable
- **Standards-Based**: JAX-RS, CDI, JPA

### Why Liberty?
- **MicroProfile**: Full MicroProfile 6.0 support
- **JWT Validation**: Built-in JWT authentication
- **Enterprise Ready**: IBM support and tooling
- **Lightweight**: Minimal footprint

### Why React + Vite?
- **Fast HMR**: Hot module replacement for instant feedback
- **Modern**: Latest React 18 features
- **TypeScript**: Type safety for complex state management
- **Simple Proxy**: Easy backend integration

### Why H2?
- **Zero Setup**: No external database required
- **Fast**: In-memory for quick demos
- **Compatible**: Standard SQL, easy to migrate
- **Seeding**: `import.sql` for test data

## Module Responsibilities

### scanner (Shared Library)
**Purpose**: Convert OpenAPI specs to MCP tool definitions
**Key Classes**:
- `OpenApiScanner`: Parses OpenAPI JSON
- `McpToolGenerator`: Generates tool definitions
- `McpToolDefinition`: Tool metadata model

**Design Decision**: Separate module to avoid circular dependencies

### enterprise-service (Business Logic)
**Purpose**: Core business operations (orders, customers)
**Key Patterns**:
- Panache Active Record (not Repository pattern)
- Optimistic locking with `@Version`
- Action-specific endpoints (not generic CRUD)

**Design Decision**: Keep business logic separate from AI concerns

### mcp-server (Protocol Layer)
**Purpose**: MCP protocol implementation with security
**Key Components**:
- `McpToolRegistry`: Tool discovery and caching
- `McpToolExecutor`: HTTP client for backend calls
- `BackendGuard`: JWT validation filter
- `AuditLogger`: Compliance logging

**Design Decision**: Separate security and protocol concerns from business logic

### agent-service (AI Orchestration)
**Purpose**: LangChain4j integration with watsonx.ai
**Key Components**:
- `AgentBridgeAssistant`: AI agent with tool access
- `McpToolService`: Dynamic tool registration
- `ChatResource`: REST endpoint for chat

**Design Decision**: Keep AI framework separate to allow easy model swapping

### dashboard (User Interface)
**Purpose**: Chat interface with tool visibility
**Key Features**:
- Real-time chat with streaming responses
- Tool execution visibility
- Audit log streaming (SSE)

**Design Decision**: Simple, focused UI for demo purposes

## Integration Patterns

### OpenAPI → MCP Tool Flow
```
1. Enterprise Service exposes OpenAPI spec at /q/openapi
2. Scanner module parses spec and generates tool definitions
3. MCP Server caches tool definitions
4. Agent Service fetches tools on startup
5. LangChain4j registers tools with watsonx.ai
6. AI can now call tools via natural language
```

### Tool Execution Flow
```
1. User: "Cancel order 1"
2. watsonx.ai decides to call cancelOrder(id=1)
3. Agent Service → MCP Server with JWT
4. MCP Server validates JWT and parameters
5. MCP Server → Enterprise Service HTTP call
6. Enterprise Service executes business logic
7. Response flows back with audit trail
```

## Deployment Architecture

### Development
```
Local Machine:
├── 4 Java processes (enterprise, mcp, agent, scanner)
├── 1 Node process (Vite dev server)
└── 1 H2 in-memory database
```

### Production (Recommended)
```
Kubernetes Cluster:
├── enterprise-service (3 replicas)
├── mcp-server (2 replicas)
├── agent-service (2 replicas)
├── dashboard (Nginx static hosting)
└── PostgreSQL (managed service)
```

## Configuration Strategy

### Environment-Based Config
```properties
# Dev: application.properties
%dev.quarkus.datasource.jdbc.url=jdbc:h2:mem:devdb

# Prod: Environment variables
%prod.quarkus.datasource.jdbc.url=${DATABASE_URL}
```

### Secrets Management
- **Dev**: `.env` file (gitignored)
- **Prod**: Kubernetes secrets or vault
- **Never**: Hardcoded in source code

## Performance Targets

### Response Times
- Chat endpoint: < 2 seconds (including LLM)
- Tool execution: < 500ms
- OpenAPI scan: < 1 second (cached after first scan)

### Throughput
- 100 concurrent users (demo scale)
- 1000 requests/minute per service
- 10 tool calls per chat session

## Security Architecture

### Authentication Flow
```
1. Dashboard → Agent Service (no auth for demo)
2. Agent Service → MCP Server (JWT bearer token)
3. MCP Server → Enterprise Service (no auth, internal)
```

### Authorization
- **Tool-level**: MCP Server validates tool exists
- **Parameter-level**: JSON schema validation
- **Business-level**: Enterprise Service enforces rules

### Data Protection
- **In Transit**: HTTPS in production
- **At Rest**: Database encryption
- **In Logs**: PII redaction before logging

## Extensibility Points

### Adding New Tools
1. Add endpoint to Enterprise Service with OpenAPI annotations
2. Quarkus hot-reloads automatically
3. Click "Refresh" in dashboard
4. New tool available immediately

### Adding New AI Models
1. Update `application.properties` with new model ID
2. Restart agent-service
3. No code changes required

### Adding New Security Rules
1. Implement new filter in MCP Server
2. Register in `server.xml` or `application.properties`
3. Deploy updated MCP Server

## Monitoring Strategy

### Health Endpoints
- `/q/health/live`: Service is running
- `/q/health/ready`: Service can handle requests
- `/q/metrics`: Prometheus-compatible metrics

### Audit Trail
- All tool calls logged with:
  - Timestamp
  - Tool name
  - Parameters (PII redacted)
  - Result
  - Duration
  - User context (if available)

## Migration Path

### From Demo to Production
1. **Database**: H2 → PostgreSQL
2. **Auth**: Demo token → OAuth2/OIDC
3. **Secrets**: .env → Vault
4. **Deployment**: Local → Kubernetes
5. **Monitoring**: Logs → ELK/Splunk
6. **Scaling**: Single instance → Multiple replicas

## Architecture Decisions Log

### ADR-001: Separate MCP Server
**Decision**: MCP protocol in separate service (not embedded in agent-service)
**Rationale**: 
- Security isolation
- Independent scaling
- Protocol evolution without affecting AI logic

### ADR-002: Panache Active Record
**Decision**: Use Panache active-record pattern, not repositories
**Rationale**:
- Less boilerplate
- Simpler for demo purposes
- Easy to understand for hackathon

### ADR-003: Action-Specific Endpoints
**Decision**: `/cancel` instead of generic `/update`
**Rationale**:
- Better tool names for AI
- Clearer business intent
- Easier to secure (specific permissions)

### ADR-004: OpenAPI-Driven Tool Discovery
**Decision**: Generate tools from OpenAPI, not manual registration
**Rationale**:
- Single source of truth
- Automatic synchronization
- Reduces human error

## Future Enhancements

### Phase 2 (Post-Hackathon)
- [ ] Multi-tenancy support
- [ ] Tool versioning
- [ ] Async tool execution
- [ ] Tool composition (chaining)

### Phase 3 (Production)
- [ ] OAuth2 authentication
- [ ] Rate limiting per user
- [ ] Tool usage analytics
- [ ] A/B testing for prompts

## References

- [Quarkus Documentation](https://quarkus.io/guides/)
- [MicroProfile Specifications](https://microprofile.io/)
- [LangChain4j Documentation](https://docs.langchain4j.dev/)
- [IBM watsonx.ai](https://www.ibm.com/products/watsonx-ai)