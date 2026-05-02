# AgentBridge

> **IBM Dev Day: Bob Edition — AI Agents Track**
>
> _"AgentBridge uses IBM Bob to make any Java microservice AI-agent-ready in minutes, accelerating feature delivery and agent adoption simultaneously."_

---

## What is AgentBridge?

AgentBridge is a full-stack platform that bridges the gap between natural language and enterprise Java microservices. Users type plain English into a chat interface; an AI agent powered by IBM watsonx Granite interprets the request, calls the correct business operation, and replies in plain English with the result.

The headline capability: **IBM Bob generates new Java features on demand** — a developer describes what they want ("Add a POST /orders/{id}/cancel endpoint with JWT validation"), Bob writes the code, and the new capability is automatically registered as an agent-ready MCP tool without any manual wiring.

---

## Architecture

```
User (Browser)
    │
    ▼
┌─────────────────────────────────────────────────────┐
│  Dashboard  (React 18 + Vite + TypeScript, :5173)   │
│  ┌──────────┐  ┌──────────────┐  ┌───────────────┐  │
│  │  Tools   │  │     Chat     │  │    Audit      │  │
│  │  Panel   │  │    Panel     │  │    Panel      │  │
│  └──────────┘  └──────────────┘  └───────────────┘  │
└─────────────────────────────────────────────────────┘
         │                │
         ▼                ▼
┌─────────────────────────────────────────────────────┐
│  agent-service  (Quarkus 3 + LangChain4j, :8081)    │
│                                                     │
│  POST /api/chat  ──►  AgentBridgeAssistant          │
│                        (watsonx Granite 3 8B)       │
│                              │                      │
│                    ┌─────────┴──────────┐           │
│                    ▼                    ▼           │
│             McpToolService        DevelopmentTool   │
│             (order CRUD)          (IBM Bob bridge)  │
└─────────────────────────────────────────────────────┘
```

---

## Key Components

### Backend — `agentbridge-backend/agent-service`

| Package | Purpose |
|---|---|
| `AgentBridgeAssistant` | LangChain4j `@RegisterAiService` — orchestrates LLM + tool selection |
| `ChatResource` | JAX-RS `POST /api/chat` — receives user messages, returns AI replies |
| `McpToolService` | `@Tool` methods for order CRUD (list, get, create, cancel) via MCP |
| `DevelopmentTool` | `@Tool developFeature` — calls IBM Bob to generate new Java features |
| `bob/` | Bob API client, CLI client, sandbox security validator |
| `filter/ChatAuditFilter` | JAX-RS filter — logs every chat request/response with PII redaction |
| `util/PiiRedactor` | Regex-based redaction of emails, phone numbers, card numbers |
| `model/` | DTOs: `ChatRequest`, `ChatResponse`, `ToolCallRequest`, `ToolCallResponse` |
| `resource/ToolsResource` | `GET /api/tools`, `POST /api/refresh` — proxies to MCP tool registry |

**Runtime:** Quarkus 3.15.2 · Java 21 · LangChain4j 0.26.1 · IBM watsonx Granite 3 8B Instruct

### Frontend — `agentbridge-frontend/dashboard`

| Component | Purpose |
|---|---|
| `ChatPanel` | Natural-language chat with typing indicators and Bob generation state |
| `ToolsPanel` | Live view of registered MCP tools, highlights new tools after refresh |
| `AuditPanel` | Real-time SSE stream of tool calls with PII-redacted summaries |
| `useChat` | Manages message history with `localStorage` persistence across refreshes |
| `useSessionId` | Generates per-tab UUID wired to agent-service memory window |
| `useAuditStream` | Hydrates from snapshot then subscribes to live SSE events |

**Runtime:** React 18 · Vite 5 · TypeScript 5

---

## IBM Bob Integration

Bob is the AI code-generation engine at the core of the demo story. When a user types _"Add an order cancellation endpoint using IBM Bob"_ into the chat:

1. The LLM recognises a build request and calls `DevelopmentTool.developFeature()`
2. `BobSandbox` validates the action and blocks any path traversal attempts
3. `BobApiClient` sends the request to the Bob API (or runs a realistic simulation if Bob is unreachable)
4. On success, the MCP tool registry is automatically refreshed
5. The Tools Panel updates live, showing the new tool

**Security constraints on Bob (AC-9):**
- Bob may only write inside `enterprise-service/src` (sandbox root)
- Allowed file types: `.java`, `.properties`, `.sql`
- Protected files that can never be overwritten: `pom.xml`, `.env`, `application.properties`
- Allowed actions: `create`, `update`, `remove`, `fix`, `test`, `refactor`

---

## Getting Started

### Prerequisites

- Java 21 (Temurin recommended)
- Maven 3.9+
- Node.js 20+
- IBM watsonx API key and project ID ([IBM Cloud](https://cloud.ibm.com))

### Environment setup

```bash
cp .env.example .env
# Fill in WATSONX_API_KEY and WATSONX_PROJECT_ID
```

### Run the backend

```bash
cd agentbridge-backend
mvn quarkus:dev -pl agent-service
# Service starts at http://localhost:8081
```

### Run the frontend

```bash
cd agentbridge-frontend/dashboard
npm install
npm run dev
# Dashboard opens at http://localhost:5173
```

### Run the tests

```bash
cd agentbridge-backend
mvn test -pl agent-service
# 28 unit tests: BobSandbox (14), DevelopmentTool (7), OrderTools (7)
```

---

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `WATSONX_API_KEY` | Yes | IBM watsonx API key |
| `WATSONX_PROJECT_ID` | Yes | watsonx project ID |
| `WATSONX_BASE_URL` | No | Defaults to `https://us-south.ml.cloud.ibm.com` |
| `MCP_SERVER_URL` | No | Defaults to `http://localhost:9080` |
| `MCP_SERVICE_TOKEN` | No | Service JWT for mcp-server auth, defaults to `demo-service-token` |
| `BOB_API_URL` | No | IBM Bob API endpoint, defaults to `http://localhost:3001` |
| `BOB_DEMO_MODE` | No | Set `true` to use Bob simulation without a live Bob instance |
| `PROJECT_ROOT` | No | Path to `agentbridge-backend/`, used by Bob sandbox |

---

## Project Structure

```
AgentBridge/
├── agentbridge-backend/
│   ├── pom.xml                        ← Maven parent
│   └── agent-service/                 ← Main service (Quarkus)
│       └── src/main/java/com/agentbridge/agent/
│           ├── bob/                   ← IBM Bob integration
│           ├── filter/                ← Audit logging filter
│           ├── model/                 ← DTOs
│           ├── resource/              ← REST endpoints
│           ├── tools/                 ← @Tool implementations
│           └── util/                  ← PII redactor
├── agentbridge-frontend/
│   └── dashboard/                     ← React 18 + Vite dashboard
│       └── src/
│           ├── components/            ← Chat, Tools, Audit panels
│           ├── hooks/                 ← useChat, useTools, useAuditStream
│           └── api/                   ← HTTP + SSE client layer
├── Agent_service_test/                ← Bob session logs, test plans, prompts
├── .bob/                              ← IBM Bob rules and skills config
├── .env.example                       ← Environment variable template
├── .gitignore
└── README.md
```

---

## Demo Script (2-minute pitch)

1. Open the dashboard — **Tools Panel** shows 5 registered order management tools
2. Chat: _"List my orders"_ → agent calls `listOrders`, returns real data
3. Chat: _"Cancel order 1001"_ → agent calls `cancelOrder`, confirms cancellation
4. Chat: _"Add an order cancellation endpoint using IBM Bob"_ → Bob generating state appears, new tool registers automatically in the Tools Panel
5. **Pitch:** "8 enterprise REST endpoints became fully authenticated, agent-ready MCP tools in under 3 minutes — powered by IBM Bob."

---

## Built With

- [IBM watsonx](https://www.ibm.com/watsonx) — Granite 3 8B Instruct LLM
- [IBM Bob](https://www.ibm.com/bob) — AI-powered Java code generation
- [Quarkus](https://quarkus.io) — Supersonic Subatomic Java
- [LangChain4j](https://github.com/langchain4j/langchain4j) — Java LLM orchestration
- [React](https://react.dev) + [Vite](https://vitejs.dev) — Frontend
