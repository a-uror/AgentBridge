# AgentBridge

> **IBM Dev Day: Bob Edition — AI Agents Track**
>
> _"AgentBridge makes any Java microservice AI-agent-ready in minutes — zero manual wiring, full audit trail, IBM Bob on demand."_

---

## What is AgentBridge?

AgentBridge is a full-stack middleware platform that closes the gap between a REST API and an AI agent. It automatically scans a Java service's OpenAPI spec, registers every endpoint as a typed, secured MCP (Model Context Protocol) tool, and exposes those tools to an IBM watsonx-powered natural-language agent.

Users interact through a three-panel React dashboard — chat in plain English, manage tools visually, watch every backend call stream through a real-time PII-redacted audit log. Structured forms let operators invoke tools directly without chat.

**IBM Bob generates new Java features on demand.** Describe what you want, Bob writes the code, and the new capability is automatically picked up by the scanner, registered in the tool registry, and usable by the agent — all without redeployment.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│           Dashboard UI  (React 18 + Vite + TypeScript)  :5173   │
│    ┌──────────────┐  ┌─────────────────┐  ┌──────────────────┐  │
│    │  Tools Panel │  │   Chat Panel    │  │  Audit Log Panel │  │
│    │  ⊞ Form btns │  │  watsonx agent  │  │  SSE live stream │  │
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
| `agent-service` | 8081 | Quarkus 3 · LangChain4j 0.26 · watsonx | Natural-language AI agent, IBM Bob bridge |
| `dashboard-ui` | 5173 | React 18 · Vite 5 · TypeScript 5 | 3-column dashboard: Tools / Chat / Audit |

---

## Prerequisites

- **Java 21** (Temurin recommended)
- **Maven 3.9+**
- **Node.js 20+**
- **IBM watsonx.ai** account — API key and Project ID ([IBM Cloud](https://cloud.ibm.com))

---

## Getting Started

### 1. Clone and configure secrets

```bash
git clone <your-repo-url>
cd AgentBridge
```

Create the env files (one per service, same values are fine for local dev):

```bash
# Copy examples
cp agentbridge-backend/agent-service/.env.example       agentbridge-backend/agent-service/.env
cp agentbridge-backend/enterprise-service/.env.example  agentbridge-backend/enterprise-service/.env
```

Required variables in each `.env`:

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

Starts on **http://localhost:8090**. On first start it seeds **20 Kenyan demo customers** (IDs 1–20) and **20 orders** (IDs 1001–1020).

### 3. Start the MCP server

```bash
cd agentbridge-backend/mcp-server
mvn liberty:run
```

Starts on **http://localhost:9080**. On startup it calls `GET /q/openapi` on the enterprise service and registers all endpoints as MCP tools.

### 4. Start the agent service

```bash
cd agentbridge-backend/agent-service
mvn quarkus:dev
```

Starts on **http://localhost:8081**.

### 5. Start the dashboard

```bash
cd agentbridge-frontend/dashboard
npm install
npm run dev
```

Opens at **http://localhost:5173**.

---

## Using the Dashboard

### Chat Panel — natural language

| What you type | What happens |
|---------------|-------------|
| `List all customers` | Calls `listCustomers`, returns all 20 in plain English |
| `Show me all new orders` | Calls `listOrdersByStatus("NEW")` |
| `Create an order for 5 laptops at $999 for Wanjiku` | Calls `createOrder` with extracted parameters |
| `Cancel order 1001` | Calls `cancelOrder(1001)`, shows updated status |
| `Get customer 3` | Calls `getCustomer(3)`, shows full details |
| `Update customer 5 name to Jane Otieno email jane@co.ke` | Calls `updateCustomer(5, ...)` |
| `Delete customer 7` | Calls `deleteCustomer(7)`, reports how many orders were removed |
| `Refresh the tools` | Calls `refreshToolRegistry`, re-scans OpenAPI |

### Tools Panel — structured forms

Every tool card shows a **⊞ Form** button. Click it to open a modal with labelled text inputs — no chat needed. Form submissions appear in the Audit Log with a yellow **form** badge.

### Audit Log Panel

- Live SSE stream — entries arrive within milliseconds of each tool call
- **Green** card = success &nbsp;|&nbsp; **Red** card = error
- **Blue `agent`** badge = called via chat &nbsp;|&nbsp; **Yellow `form`** badge = called via form
- Emails and phone numbers are automatically masked (PII redaction)
- Click **Errors** to filter to failed calls only

---

## Environment Variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `WATSONX_API_KEY` | ✅ | — | IBM watsonx.ai API key |
| `WATSONX_PROJECT_ID` | ✅ | — | watsonx project ID |
| `WATSONX_BASE_URL` | No | `https://us-south.ml.cloud.ibm.com` | watsonx endpoint |
| `MCP_SERVICE_TOKEN` | No | `dev-service-token` | Shared secret for service-to-service auth |
| `MCP_SERVER_URL` | No | `http://localhost:9080` | MCP server base URL (agent-service) |
| `BOB_API_URL` | No | `http://localhost:3001` | IBM Bob API endpoint |
| `BOB_DEMO_MODE` | No | `false` | Set `true` to run Bob in simulation mode |
| `PROJECT_ROOT` | No | `.` | Path to `agentbridge-backend/` (Bob sandbox root) |

---

## Security Model

| Layer | Mechanism |
|-------|-----------|
| Dashboard → MCP | `Authorization: Bearer <token>` |
| Agent → MCP | `Authorization: Bearer <MCP_SERVICE_TOKEN>` |
| MCP → Enterprise | `X-Service-Token: <MCP_SERVICE_TOKEN>` |
| URL allowlisting | `BackendGuard` rejects any URL not in the configured allowlist |
| SSRF protection | `SsrfGuard` blocks private/loopback IPs in all outbound calls |
| Rate limiting | 100 requests/minute per caller — returns HTTP 429 when exceeded |
| PII redaction | Emails and phone numbers masked in all audit log entries |
| Bob sandbox | Writes restricted to `enterprise-service/src/`; only `.java`, `.properties`, `.sql` |

---

## Running Tests

```bash
# All backend modules
cd agentbridge-backend
mvn clean test

# Single module
mvn test -pl enterprise-service
mvn test -pl agent-service
```

---

## API Reference

### Enterprise Service `:8090`

| Method | Path | Operation |
|--------|------|-----------|
| GET | `/orders` | List all orders |
| GET | `/orders/{id}` | Get order by ID |
| POST | `/orders` | Create order |
| DELETE | `/orders/{id}` | Cancel order |
| GET | `/customers` | List all customers |
| GET | `/customers/{id}` | Get customer by ID |
| POST | `/customers` | Create customer |
| PUT | `/customers/{id}` | Update customer |
| DELETE | `/customers/{id}` | Delete customer + cascade orders |
| GET | `/q/openapi` | OpenAPI spec (read by scanner) |
| GET | `/q/swagger-ui` | Swagger UI |

### MCP Server `:9080`

| Method | Path | Operation |
|--------|------|-----------|
| POST | `/mcp/tools/list` | List registered tools |
| POST | `/mcp/tools/call` | Execute a tool |
| POST | `/mcp/refresh` | Re-scan OpenAPI, update registry |
| GET | `/mcp/audit` | Audit snapshot |
| GET | `/mcp/audit/stream` | Live SSE audit stream |

### Agent Service `:8081`

| Method | Path | Operation |
|--------|------|-----------|
| POST | `/api/chat` | Send natural-language message |
| GET | `/api/health` | Health check |

---

## Project Structure

```
AgentBridge/
├── agentbridge-backend/
│   ├── enterprise-service/          Orders & Customers API (Quarkus + H2)
│   ├── mcp-server/                  MCP protocol server (IBM Liberty)
│   ├── agent-service/               AI agent + IBM Bob bridge (Quarkus + LangChain4j)
│   └── scanner/                     OpenAPI → ToolDefinition parser (Java library)
├── agentbridge-frontend/
│   └── dashboard/                   React 18 + Vite dashboard
│       └── src/
│           ├── components/          ChatPanel, ToolsPanel, AuditPanel, FormModal
│           ├── hooks/               useChat, useTools, useAuditStream, useSessionId
│           ├── api/                 HTTP + SSE client layer
│           └── types/               TypeScript interfaces
├── Agents_service_tests/            Bob session logs, test scripts, prompt history
├── DEMO_SCRIPT.md                   Live demo guide (3-minute pitch)
├── ACCEPTANCE_CRITERIA.md           AC-1 to AC-9 checklist
├── .gitignore
└── README.md
```

---

## Demo Script (3 minutes)

See [`DEMO_SCRIPT.md`](DEMO_SCRIPT.md) for the full guide including fallback plans.

**Quick summary:**
1. Open dashboard — 9 tools registered, green Live dot
2. Chat: `"List all customers"` → 20 Kenyan customers from live H2 database
3. Chat: `"Create an order for 3 laptops at $999 for Wanjiku"` → order created, ID shown
4. Chat: `"Cancel order 1001"` → status updated, audit log shows green ✓
5. Use **⊞ Form** on createCustomer → fill name + email → submit → yellow form badge in audit
6. IBM Bob demo → new endpoint generated → **↻ Refresh** → NEW badge appears → agent uses new tool

---

## Built With

- [IBM watsonx.ai](https://www.ibm.com/watsonx) — `meta-llama/llama-3-3-70b-instruct` via managed inference
- [IBM Bob](https://www.ibm.com/bob) — AI-powered Java code generation
- [Quarkus](https://quarkus.io) — Supersonic Subatomic Java
- [LangChain4j](https://github.com/langchain4j/langchain4j) — Java LLM orchestration
- [IBM OpenLiberty](https://openliberty.io) — MCP server runtime
- [React](https://react.dev) + [Vite](https://vitejs.dev) — Frontend dashboard

---

*IBM Dev Day: Bob Edition · AI Agents Track · 2026*
