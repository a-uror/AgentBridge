# AgentBridge

AgentBridge is a full-stack middleware platform that bridges Java REST microservices with AI agents. It automatically scans an OpenAPI specification, registers every endpoint as a typed, secured MCP (Model Context Protocol) tool, and exposes those tools to an IBM watsonx-powered natural-language agent — without any manual wiring.

Users interact through a three-panel React dashboard: chat in plain English, manage tools visually, and watch every backend call stream through a real-time PII-redacted audit log.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│           Dashboard UI  (React 18 + Vite + TypeScript)  :5173   │
│    ┌──────────────┐  ┌─────────────────┐  ┌──────────────────┐  │
│    │  Tools Panel │  │   Chat Panel    │  │  Audit Log Panel │  │
│    │  Form modals │  │  watsonx agent  │  │  SSE live stream │  │
│    └──────────────┘  └────────┬────────┘  └────────┬─────────┘  │
└───────────────────────────────┼─────────────────────┼───────────┘
                                │ POST /api/chat       │ SSE
                                ▼                       ▼
                    ┌─────────────────────┐  ┌──────────────────────┐
                    │   Agent Service     │  │     MCP Server       │
                    │   :8081             │  │     :9080            │
                    │   Quarkus +         │  │  IBM Liberty +       │
                    │   LangChain4j +     │──│  MicroProfile        │
                    │   IBM watsonx LLM   │  │  JWT · Rate Limit    │
                    └─────────────────────┘  │  Idempotency · Audit │
                                             │  PII Redaction       │
                                             └──────────┬───────────┘
                                                        │ X-Service-Token
                                                        ▼
                                          ┌─────────────────────────┐
                                          │   Enterprise Service    │
                                          │   :8090                 │
                                          │   Quarkus 3 + Panache   │
                                          │   Orders & Customers    │
                                          │   H2 (file-based)       │
                                          └─────────────────────────┘
```

### Modules

| Module | Port | Stack | Purpose |
|--------|------|-------|---------|
| `enterprise-service` | 8090 | Quarkus 3.9 · Panache · H2 | Orders & Customers CRUD REST API |
| `scanner` | — | Java library | Parses OpenAPI specs → `ToolDefinition` objects |
| `mcp-server` | 9080 | IBM Liberty · MicroProfile 6.1 | MCP protocol: JWT auth, rate-limiting, idempotency, PII-redacted audit SSE |
| `agent-service` | 8081 | Quarkus 3 · LangChain4j 0.26 · watsonx | Natural-language AI agent |
| `dashboard` | 5173 | React 18 · Vite 5 · TypeScript 5 | 3-column dashboard: Tools / Chat / Audit |

---

## Prerequisites

- **Java 21** (Temurin recommended)
- **Maven 3.9+**
- **Node.js 20+**
- **IBM watsonx.ai** account — API key and Project ID ([IBM Cloud](https://cloud.ibm.com))

---

## Getting Started

### 1. Clone and configure environment variables

```bash
git clone https://github.com/a-uror/AgentBridge.git
cd AgentBridge
```

Each service reads its configuration from a `.env` file. Copy the examples and fill in your credentials:

```bash
cp agentbridge-backend/agent-service/.env.example       agentbridge-backend/agent-service/.env
cp agentbridge-backend/enterprise-service/.env.example  agentbridge-backend/enterprise-service/.env
```

Required variables:

```env
WATSONX_API_KEY=<your-ibm-watsonx-api-key>
WATSONX_PROJECT_ID=<your-project-id>
WATSONX_BASE_URL=https://us-south.ml.cloud.ibm.com

# Must match across all services
MCP_SERVICE_TOKEN=<any-random-secret-string>
```

### 2. Start the enterprise service

```bash
cd agentbridge-backend/enterprise-service
mvn quarkus:dev
```

Runs on **http://localhost:8090**. Seeds 20 demo customers and 20 orders on first start.

### 3. Start the MCP server

```bash
cd agentbridge-backend/mcp-server
mvn liberty:run
```

Runs on **http://localhost:9080**. On startup it calls `GET /q/openapi` on the enterprise service and registers all endpoints as MCP tools.

### 4. Start the agent service

```bash
cd agentbridge-backend/agent-service
mvn quarkus:dev
```

Runs on **http://localhost:8081**.

### 5. Start the dashboard

```bash
cd agentbridge-frontend/dashboard
npm install
npm run dev
```

Opens at **http://localhost:5173**.

> **Windows convenience:** Use `scripts/start-all.ps1` to launch all four services in separate terminals.

---

## Using the Dashboard

### Chat Panel

Send natural-language instructions to the watsonx agent. The agent resolves the intent, selects the appropriate MCP tool, calls the enterprise service, and returns the result in plain English.

Example inputs:

| Message | Tool invoked |
|---------|-------------|
| `List all customers` | `listCustomers` |
| `Show me all new orders` | `listOrdersByStatus("NEW")` |
| `Create an order for 5 laptops at $999 for Wanjiku` | `createOrder` |
| `Cancel order 1001` | `cancelOrder(1001)` |
| `Get customer 3` | `getCustomer(3)` |
| `Update customer 5 name to Jane Otieno email jane@co.ke` | `updateCustomer(5, ...)` |
| `Delete customer 7` | `deleteCustomer(7)` |
| `Refresh the tools` | `refreshToolRegistry` |

### Tools Panel

Displays all registered MCP tools. Each card has a **Form** button that opens a structured input modal — allowing direct tool invocation without chat. Form submissions appear in the Audit Log with a distinct badge.

### Audit Log Panel

- Live SSE stream — entries arrive within milliseconds of each tool call
- **Green** = success &nbsp;|&nbsp; **Red** = error
- **`agent`** badge = invoked via chat &nbsp;|&nbsp; **`form`** badge = invoked via form modal
- Emails and phone numbers are automatically masked (PII redaction)
- Filter to failed calls only using the **Errors** toggle

---

## Environment Variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `WATSONX_API_KEY` | Yes | — | IBM watsonx.ai API key |
| `WATSONX_PROJECT_ID` | Yes | — | watsonx project ID |
| `WATSONX_BASE_URL` | No | `https://us-south.ml.cloud.ibm.com` | watsonx regional endpoint |
| `MCP_SERVICE_TOKEN` | No | `dev-service-token` | Shared secret for service-to-service auth |
| `MCP_SERVER_URL` | No | `http://localhost:9080` | MCP server base URL (read by agent-service) |

---

## Security

| Layer | Mechanism |
|-------|-----------|
| Dashboard → MCP | `Authorization: Bearer <token>` |
| Agent → MCP | `Authorization: Bearer <MCP_SERVICE_TOKEN>` |
| MCP → Enterprise | `X-Service-Token: <MCP_SERVICE_TOKEN>` |
| URL allowlisting | `BackendGuard` rejects any URL outside the configured allowlist |
| SSRF protection | `SsrfGuard` blocks private/loopback IPs on all outbound calls |
| Rate limiting | 100 requests/minute per caller — HTTP 429 when exceeded |
| PII redaction | Emails and phone numbers masked in all audit log entries |

---

## Running Tests

```bash
# All backend modules
cd agentbridge-backend
mvn clean test

# Individual modules
mvn test -pl enterprise-service
mvn test -pl agent-service
mvn test -pl scanner
```

---

## API Reference

### Enterprise Service — `:8090`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/orders` | List all orders |
| GET | `/orders/{id}` | Get order by ID |
| POST | `/orders` | Create order |
| DELETE | `/orders/{id}` | Cancel order |
| GET | `/customers` | List all customers |
| GET | `/customers/{id}` | Get customer by ID |
| POST | `/customers` | Create customer |
| PUT | `/customers/{id}` | Update customer |
| DELETE | `/customers/{id}` | Delete customer (cascades orders) |
| GET | `/q/openapi` | OpenAPI spec |
| GET | `/q/swagger-ui` | Swagger UI |

### MCP Server — `:9080`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/mcp/tools/list` | List registered tools |
| POST | `/mcp/tools/call` | Execute a tool |
| POST | `/mcp/refresh` | Re-scan OpenAPI and update registry |
| GET | `/mcp/audit` | Audit log snapshot |
| GET | `/mcp/audit/stream` | Live SSE audit stream |

### Agent Service — `:8081`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/chat` | Send a natural-language message |
| GET | `/api/health` | Health check |

---

## Project Structure

```
AgentBridge/
├── agentbridge-backend/
│   ├── pom.xml                          Parent POM (multi-module)
│   ├── enterprise-service/              Orders & Customers REST API (Quarkus + H2)
│   ├── mcp-server/                      MCP protocol server (IBM Liberty + MicroProfile)
│   ├── agent-service/                   AI agent (Quarkus + LangChain4j + watsonx)
│   └── scanner/                         OpenAPI → ToolDefinition parser (Java library)
├── agentbridge-frontend/
│   └── dashboard/                       React 18 + Vite dashboard
│       └── src/
│           ├── components/              ChatPanel, ToolsPanel, AuditPanel, FormModal
│           ├── hooks/                   useChat, useTools, useAuditStream, useSessionId
│           ├── api/                     HTTP + SSE client layer
│           └── types/                   TypeScript interfaces
├── Agents_service_tests/                Test scripts and prompt history
│   ├── prompts/                         Numbered prompt files (01–10)
│   └── test-chat-audit.ps1              Chat + audit integration test
├── scripts/                             Utility and startup scripts
│   ├── start-all.ps1                    Start all services (Windows)
│   ├── start-all.sh                     Start all services (Unix)
│   ├── reset-database.ps1               Reset H2 database to seed state
│   ├── smoke-test.sh                    Basic connectivity smoke test
│   └── test-agent-backend-integration.ps1  End-to-end integration test
├── bob_sessions/                        IBM Bob session logs and screenshots
├── logs/                                Runtime service logs
├── prompts/                             Claude Code build prompts (001–005)
├── .env.example                         Root environment variable template
└── README.md
```

---

## Built With

- [IBM watsonx.ai](https://www.ibm.com/watsonx) — `meta-llama/llama-3-3-70b-instruct` via managed inference
- [Quarkus](https://quarkus.io) — Java microservice runtime
- [LangChain4j](https://github.com/langchain4j/langchain4j) — Java LLM orchestration
- [IBM OpenLiberty](https://openliberty.io) — MCP server runtime
- [React](https://react.dev) + [Vite](https://vitejs.dev) — Frontend dashboard

---

*IBM Dev Day: Bob Edition · AI Agents Track · 2026*
