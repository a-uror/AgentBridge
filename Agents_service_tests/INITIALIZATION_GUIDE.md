# AgentBridge Initialization Guide

## 🎯 Project Overview

**AgentBridge** is an IBM hackathon project demonstrating how IBM Bob accelerates AI agent development. The system automatically converts Java microservice REST APIs into AI-callable tools using the Model Context Protocol (MCP).

### Architecture Components

```
┌─────────────────────────────────────────────────────────────────┐
│                     Frontend (React + Vite)                      │
│                    dashboard (Port 5173)                      │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓
┌─────────────────────────────────────────────────────────────────┐
│                  Agent Service (Quarkus)                         │
│         LangChain4j + IBM watsonx Granite 3 8B                   │
│                      Port 8080                                   │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓
┌─────────────────────────────────────────────────────────────────┐
│              MCP Server (IBM Open Liberty)                       │
│    JWT Auth + Rate Limiting + Audit + Security Guards           │
│                      Port 9080                                   │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓
┌─────────────────────────────────────────────────────────────────┐
│            Enterprise Service (Quarkus + H2)                     │
│         Order/Customer REST API + OpenAPI                        │
│                      Port 8090                                   │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📋 Prerequisites

### Required Software

| Tool | Version | Purpose | Verification Command |
|------|---------|---------|---------------------|
| **Java JDK** | 21 (Temurin recommended) | Backend runtime | `java -version` |
| **Maven** | 3.9+ | Build tool | `mvn -version` |
| **Node.js** | 18+ or 20+ | Frontend runtime | `node --version` |
| **npm** | 9+ | Package manager | `npm --version` |
| **Git** | Any recent | Version control | `git --version` |

### IBM watsonx Credentials

The agent-service requires IBM watsonx.ai credentials to connect to the Granite 3 8B Instruct model.

#### How to Obtain watsonx Credentials

1. **Access IBM Cloud**: Go to [cloud.ibm.com](https://cloud.ibm.com)
2. **Create/Access watsonx.ai Instance**:
   - Navigate to Catalog → AI / Machine Learning → watsonx.ai
   - Create a new instance or use existing one
3. **Get API Key**:
   - Go to IBM Cloud → Manage → Access (IAM) → API keys
   - Create a new API key or use existing
   - Save the key securely (you won't see it again)
4. **Get Project ID**:
   - Open watsonx.ai Studio
   - Navigate to Projects
   - Create or select a project
   - Copy the Project ID from project settings

**Important**: Keep these credentials secure and never commit them to version control.

---

## 🚀 Quick Start

### Step 1: Environment Configuration

Create a `.env` file in the project root:

```bash
# Copy the example file
cp .env.example .env
```

Edit `.env` with your credentials:

```bash
# IBM watsonx.ai Configuration
WATSONX_API_KEY=your-actual-api-key-here
WATSONX_PROJECT_ID=your-actual-project-id-here
WATSONX_BASE_URL=https://us-south.ml.cloud.ibm.com

# MCP Server Security
MCP_JWT_SECRET=change-me-in-production-use-openssl-rand-base64-64
MCP_SERVICE_TOKEN=agent-service-secret-token

# Service URLs (defaults for local development)
ENTERPRISE_SERVICE_URL=http://localhost:8090
MCP_SERVER_URL=http://localhost:9080
OPENAPI_SPEC_URL=http://localhost:8090/q/openapi
```

### Step 2: Build Backend Modules

Build all backend services in order:

```bash
# Navigate to backend directory
cd agentbridge-backend

# Build all modules (skip tests for faster initial build)
mvn clean install -DskipTests

# Expected output: BUILD SUCCESS for all 4 modules
# - enterprise-service
# - scanner
# - mcp-server
# - agent-service
```

### Step 3: Build Frontend

```bash
# Navigate to frontend directory
cd agentbridge-frontend/dashboard

# Install dependencies
npm install

# Verify build works
npm run build

# Expected output: dist/ directory created successfully
```

---

## 🏃 Running the System

### Terminal Layout

You'll need **4 terminal windows** running simultaneously:

#### Terminal 1: Enterprise Service (Port 8090)

```bash
cd agentbridge-backend
mvn quarkus:dev -pl enterprise-service

# Wait for: "Listening on: http://localhost:8090"
# OpenAPI available at: http://localhost:8090/q/openapi
# Swagger UI at: http://localhost:8090/q/swagger-ui
```

#### Terminal 2: MCP Server (Port 9080)

```bash
cd agentbridge-backend
mvn liberty:dev -pl mcp-server

# Wait for: "The defaultServer server is ready to run a smarter planet"
# MCP endpoints available at: http://localhost:9080/mcp/*
```

#### Terminal 3: Agent Service (Port 8080)

```bash
cd agentbridge-backend
mvn quarkus:dev -pl agent-service

# Wait for: "Listening on: http://localhost:8080"
# Requires valid WATSONX_API_KEY and WATSONX_PROJECT_ID
```

#### Terminal 4: Frontend Dashboard (Port 5173)

```bash
cd agentbridge-frontend/dashboard
npm run dev

# Wait for: "Local: http://localhost:5173/"
# Open browser to: http://localhost:5173
```

---

## ✅ Verification Checklist

### Backend Health Checks

Run these commands to verify all services are running:

```bash
# Enterprise Service
curl http://localhost:8090/q/health
# Expected: {"status":"UP",...}

curl http://localhost:8090/orders
# Expected: JSON array with 5 seeded orders

# MCP Server
curl http://localhost:9080/health/live
# Expected: {"status":"UP",...}

# Agent Service
curl http://localhost:8080/q/health
# Expected: {"status":"UP",...}
```

### Frontend Verification

1. Open browser to `http://localhost:5173`
2. Verify 3-column layout appears:
   - **Left**: Tools Panel (should show 5-6 tools)
   - **Center**: Chat Panel
   - **Right**: Audit Panel
3. Click "Refresh" in Tools Panel
4. Type in chat: "List my orders"
5. Verify response appears with order data
6. Check Audit Panel for tool call entries

---

## 🎭 IBM Bob Demo Workflow

### The "Money Shot" - Task 02

This is the centerpiece demo that shows IBM Bob's value:

**Scenario**: Add a new `POST /orders/{id}/cancel` endpoint live on stage

#### Demo Steps (3 minutes total)

1. **Show Initial State** (30 seconds)
   - Dashboard shows 5 tools in Tools Panel
   - No `cancelOrder` tool exists

2. **Open IBM Bob** (30 seconds)
   - Open `OrderResource.java` in Bob IDE
   - Paste the prompt from `prompts/02-cancel-endpoint/prompt.md`

3. **Bob Generates Code** (60 seconds)
   - Bob adds the `cancelOrder` method
   - Bob adds validation logic
   - Bob adds OpenAPI annotations
   - Bob adds unit tests
   - Accept the changes

4. **Hot Reload** (30 seconds)
   - Quarkus automatically reloads enterprise-service
   - No manual restart needed

5. **Refresh Tools** (30 seconds)
   - Click "Refresh" button in dashboard
   - Watch `cancelOrder` tool appear (green highlight)
   - Tools Panel now shows 6 tools

6. **Test via Chat** (30 seconds)
   - Type: "Cancel order 1001"
   - Agent calls the new tool
   - Audit Panel shows successful execution
   - Order status changes to CANCELLED

### Bob Task Sequence

Execute tasks in this order (see `prompts/BOB_TASKS.md` for details):

| Priority | Task | Purpose | Time |
|----------|------|---------|------|
| **P0** | Task 01 | Scaffold enhancements | 5 min |
| **P0** | Task 02 | 🎯 **DEMO MOMENT** - Cancel endpoint | 3 min |
| **P0** | Task 03 | Wire cancel into agent | 3 min |
| **P1** | Task 04 | Scanner unit tests | 5 min |
| **P1** | Task 05 | PII redactor hardening | 5 min |
| **P1** | Task 06 | Retry logic | 5 min |
| **P1** | Task 07 | Integration tests | 5 min |
| **P2** | Task 08 | Tools panel UX | 5 min |
| **P2** | Task 09 | Health checks | 5 min |
| **P2** | Task 10 | Chat export | 5 min |

**Total**: 10 Bob sessions (minimum 5 required for judging)

---

## 🔧 Troubleshooting

### Common Issues

#### 1. "Cannot connect to watsonx.ai"

**Symptoms**: Agent service fails to start or chat returns errors

**Solutions**:
- Verify `WATSONX_API_KEY` is correct (no extra spaces)
- Verify `WATSONX_PROJECT_ID` is correct
- Check IBM Cloud account has watsonx.ai access
- Verify API key has not expired
- Check network connectivity to `us-south.ml.cloud.ibm.com`

#### 2. "Port already in use"

**Symptoms**: Service fails to start with "Address already in use"

**Solutions**:
```bash
# Find process using the port (example for 8080)
# Windows:
netstat -ano | findstr :8080
taskkill /PID <process-id> /F

# Linux/Mac:
lsof -i :8080
kill -9 <process-id>
```

#### 3. "OpenAPI spec not found"

**Symptoms**: MCP Server shows 0 tools after refresh

**Solutions**:
- Verify enterprise-service is running on port 8090
- Check `http://localhost:8090/q/openapi` returns JSON
- Review mcp-server logs for connection errors
- Verify `OPENAPI_SPEC_URL` in `.env` is correct

#### 4. "Maven build fails"

**Symptoms**: `mvn clean install` fails

**Solutions**:
- Verify Java 21 is installed: `java -version`
- Clear Maven cache: `mvn clean` then retry
- Check internet connection (Maven downloads dependencies)
- Review error messages for missing dependencies

#### 5. "Frontend won't start"

**Symptoms**: `npm run dev` fails

**Solutions**:
```bash
# Clear node_modules and reinstall
rm -rf node_modules package-lock.json
npm install

# Verify Node.js version
node --version  # Should be 18+ or 20+

# Check for port conflicts
# Frontend uses port 5173
```

#### 6. "Chat doesn't respond"

**Symptoms**: Message sent but no response appears

**Solutions**:
- Check browser console for errors (F12)
- Verify agent-service is running (port 8080)
- Check agent-service logs for LLM errors
- Verify watsonx credentials are valid
- Test direct API call:
  ```bash
  curl -X POST http://localhost:8080/api/chat \
    -H "Content-Type: application/json" \
    -d '{"message":"Hello","sessionId":"test"}'
  ```

---

## 📊 Acceptance Criteria Validation

The project must satisfy these 8 criteria for the hackathon:

| AC | Criterion | Validation Method |
|----|-----------|-------------------|
| AC-1 | List orders returns real H2 data | `curl http://localhost:8090/orders` returns 5 orders |
| AC-2 | Create order via chat | Chat: "Create an order for 3 widgets" → 201 response |
| AC-3 | Cancel order via chat | Chat: "Cancel order 1001" → status changes to CANCELLED |
| AC-4 | Scanner discovers new endpoints | Add endpoint → refresh → tool appears |
| AC-5 | MCP tools are JWT-protected | Call without auth → 401 Unauthorized |
| AC-6 | Rate limiting works | 101 requests in 1 min → 429 Too Many Requests |
| AC-7 | Audit logs are PII-redacted | Check audit panel → emails masked as "a***@example.com" |
| AC-8 | Frontend shows real-time updates | Tool call → audit entry appears immediately |

### Running Acceptance Tests

```bash
# Run all backend tests
cd agentbridge-backend
mvn test

# Run integration tests (after all services are running)
mvn verify -pl enterprise-service -Dtest=HappyPathIT
```

---

## 📁 Project Structure Reference

```
AgentBridge/
├── agentbridge-backend/
│   ├── pom.xml                          # Parent POM (Java 21, Quarkus 3.8.4)
│   ├── enterprise-service/              # Port 8090 - Order/Customer API
│   │   ├── src/main/java/.../Order.java
│   │   ├── src/main/java/.../OrderResource.java
│   │   └── src/main/resources/import.sql
│   ├── scanner/                         # OpenAPI → MCP tool converter
│   │   ├── src/main/java/.../OpenApiScanner.java
│   │   └── src/main/java/.../McpToolGenerator.java
│   ├── mcp-server/                      # Port 9080 - MCP protocol server
│   │   ├── src/main/java/.../McpToolsResource.java
│   │   ├── src/main/java/.../security/
│   │   └── src/main/liberty/config/server.xml
│   └── agent-service/                   # Port 8080 - LangChain4j + watsonx
│       ├── src/main/java/.../AgentBridgeAssistant.java
│       ├── src/main/java/.../McpToolService.java
│       └── src/main/resources/application.properties
├── agentbridge-frontend/
│   └── dashboard/                    # Port 5173 - React + Vite
│       ├── src/components/
│       │   ├── ChatPanel.tsx
│       │   ├── ToolsPanel.tsx
│       │   └── AuditPanel.tsx
│       ├── src/hooks/
│       └── vite.config.ts
├── Documents/                           # Hackathon guides and context
│   ├── docs/BACKEND_IMPLEMENTATION_STRATEGY.md
│   ├── docs/FRONTEND_IMPLEMENTATION_STRATEGY.md
│   └── IBM-Bob-Dev-Day-hackathon-guide.pdf
├── prompts/                             # Bob task prompts and history
│   ├── BOB_TASKS.md                     # Complete task list
│   └── 01-scaffold-enhancements/
│       └── prompt.md
├── bob_sessions/                        # Bob session exports (for judging)
│   └── README.md
├── .env.example                         # Environment template
└── INITIALIZATION_GUIDE.md              # This file
```

---

## 🎓 Key Concepts

### Model Context Protocol (MCP)

MCP is a protocol for exposing tools/functions to AI agents. AgentBridge implements MCP over HTTP:

- **Tool Discovery**: `POST /mcp/tools/list` returns available tools
- **Tool Execution**: `POST /mcp/tools/call` executes a named tool
- **Tool Refresh**: `POST /mcp/refresh` rescans OpenAPI specs

### IBM Bob Integration

IBM Bob accelerates development by:

1. **Code Generation**: Generates complete methods with validation, error handling, and tests
2. **OpenAPI Awareness**: Automatically adds proper annotations for API documentation
3. **Test Coverage**: Creates unit and integration tests alongside production code
4. **Best Practices**: Follows enterprise patterns (optimistic locking, transaction management)

### Security Layers

The MCP Server implements multiple security controls:

1. **JWT Authentication**: MicroProfile JWT on all endpoints
2. **Rate Limiting**: Bucket4j token bucket (100 req/min per subject)
3. **Idempotency**: Caffeine cache prevents duplicate executions
4. **Backend Allowlist**: Only approved URLs can be called
5. **SSRF Guard**: Blocks private IP ranges
6. **PII Redaction**: Masks sensitive data in audit logs

---

## 📞 Support Resources

### Documentation

- **Backend Strategy**: [`Documents/docs/BACKEND_IMPLEMENTATION_STRATEGY.md`](Documents/docs/BACKEND_IMPLEMENTATION_STRATEGY.md)
- **Frontend Strategy**: [`Documents/docs/FRONTEND_IMPLEMENTATION_STRATEGY.md`](Documents/docs/FRONTEND_IMPLEMENTATION_STRATEGY.md)
- **Bob Tasks**: [`prompts/BOB_TASKS.md`](prompts/BOB_TASKS.md)
- **Hackathon Guide**: [`Documents/IBM-Bob-Dev-Day-hackathon-guide.pdf`](Documents/IBM-Bob-Dev-Day-hackathon-guide.pdf)

### Technology References

- [Quarkus Documentation](https://quarkus.io/guides/)
- [IBM Open Liberty](https://openliberty.io/docs/)
- [LangChain4j](https://docs.langchain4j.dev/)
- [IBM watsonx.ai](https://www.ibm.com/products/watsonx-ai)
- [React Documentation](https://react.dev/)
- [Vite Documentation](https://vitejs.dev/)

---

## 🎯 Next Steps

### Immediate Actions (Before Demo)

1. ✅ **Obtain watsonx Credentials**
   - Follow the "How to Obtain watsonx Credentials" section above
   - Save credentials securely

2. ✅ **Create .env File**
   - Copy `.env.example` to `.env`
   - Fill in your watsonx credentials

3. ✅ **Build All Modules**
   - Run `mvn clean install -DskipTests` in `agentbridge-backend/`
   - Run `npm install` in `agentbridge-frontend/dashboard/`

4. ✅ **Start All Services**
   - Follow the "Running the System" section
   - Verify all 4 services are healthy

5. ✅ **Test End-to-End**
   - Open dashboard at `http://localhost:5173`
   - Send test message: "List my orders"
   - Verify response and audit entries

6. ✅ **Rehearse Demo**
   - Practice Task 02 (cancel endpoint) at least twice
   - Time yourself (should be under 3 minutes)
   - Prepare for potential questions

### During Hackathon

1. **Execute Bob Tasks** (in order from `prompts/BOB_TASKS.md`)
2. **Export Bob Sessions** (save to `bob_sessions/` for judging)
3. **Take Screenshots** (before/after for each task)
4. **Document Changes** (update prompts with actual results)
5. **Test Continuously** (verify each change works before moving on)

### For Judging Submission

1. **Collect Evidence**:
   - All Bob session exports (`.md` files)
   - Screenshots of task consumption summaries
   - Before/after code diffs
   - Demo video (optional but recommended)

2. **Prepare Presentation**:
   - 5-minute demo script
   - Focus on Task 02 (the "money shot")
   - Highlight security features
   - Show audit trail

3. **Judging Criteria**:
   - **Completeness**: All 8 acceptance criteria met
   - **Creativity**: Innovative use of Bob and MCP
   - **Design**: Clean architecture and UX
   - **Effectiveness**: Measurable acceleration with Bob

---

## 🏆 Success Metrics

Your demo is successful when:

- ✅ All 4 services start without errors
- ✅ Dashboard loads and shows tools
- ✅ Chat responds to natural language
- ✅ Bob generates new endpoint in <3 minutes
- ✅ New tool appears after refresh
- ✅ Agent can use the new tool
- ✅ Audit trail shows all operations
- ✅ PII is properly redacted
- ✅ All 10 Bob tasks completed
- ✅ Evidence collected for judging

**Good luck with your hackathon! 🚀**