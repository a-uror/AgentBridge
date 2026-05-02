# AgentBridge Quick Start Checklist

Use this checklist to initialize and validate your AgentBridge hackathon project.

---

## 📋 Pre-Demo Setup (Do Once)

### 1. Prerequisites Installation

- [ ] Java 21 installed and verified (`java -version`)
- [ ] Maven 3.9+ installed (`mvn -version`)
- [ ] Node.js 18+ or 20+ installed (`node --version`)
- [ ] npm 9+ installed (`npm --version`)
- [ ] Git installed (`git --version`)

### 2. IBM watsonx Credentials

- [ ] Access IBM Cloud account at [cloud.ibm.com](https://cloud.ibm.com)
- [ ] Create or access watsonx.ai instance
- [ ] Generate API key from IBM Cloud → Manage → Access (IAM) → API keys
- [ ] Copy Project ID from watsonx.ai Studio → Projects
- [ ] Save credentials securely (never commit to git)

### 3. Environment Configuration

- [ ] Copy `.env.example` to `.env`
- [ ] Add `WATSONX_API_KEY` to `.env`
- [ ] Add `WATSONX_PROJECT_ID` to `.env`
- [ ] Generate `MCP_JWT_SECRET` using: `openssl rand -base64 64`
- [ ] Review other environment variables (defaults should work)

### 4. Initial Build

- [ ] Navigate to `agentbridge-backend/`
- [ ] Run: `mvn clean install -DskipTests`
- [ ] Verify: BUILD SUCCESS for all 4 modules
- [ ] Navigate to `agentbridge-frontend/dashboard/`
- [ ] Run: `npm install`
- [ ] Run: `npm run build`
- [ ] Verify: `dist/` directory created

---

## 🚀 Daily Startup (Every Demo Session)

### Terminal 1: Enterprise Service

```bash
cd agentbridge-backend
mvn quarkus:dev -pl enterprise-service
```

- [ ] Wait for: "Listening on: http://localhost:8090"
- [ ] Verify: `curl http://localhost:8090/q/health` returns `{"status":"UP"}`
- [ ] Verify: `curl http://localhost:8090/orders` returns 5 orders

### Terminal 2: MCP Server

```bash
cd agentbridge-backend
mvn liberty:dev -pl mcp-server
```

- [ ] Wait for: "The defaultServer server is ready to run a smarter planet"
- [ ] Verify: `curl http://localhost:9080/health/live` returns `{"status":"UP"}`

### Terminal 3: Agent Service

```bash
cd agentbridge-backend
mvn quarkus:dev -pl agent-service
```

- [ ] Wait for: "Listening on: http://localhost:8080"
- [ ] Verify: `curl http://localhost:8080/q/health` returns `{"status":"UP"}`
- [ ] Check logs for watsonx connection success

### Terminal 4: Frontend Dashboard

```bash
cd agentbridge-frontend/dashboard
npm run dev
```

- [ ] Wait for: "Local: http://localhost:5173/"
- [ ] Open browser to: http://localhost:5173
- [ ] Verify: 3-column layout appears (Tools, Chat, Audit)

---

## ✅ System Validation

### Backend Health

- [ ] Enterprise Service: http://localhost:8090/q/health → UP
- [ ] MCP Server: http://localhost:9080/health/live → UP
- [ ] Agent Service: http://localhost:8080/q/health → UP

### Frontend Functionality

- [ ] Dashboard loads at http://localhost:5173
- [ ] Tools Panel shows 5-6 tools
- [ ] Click "Refresh" button → tools reload
- [ ] Chat Panel accepts input
- [ ] Audit Panel is visible (may be empty initially)

### End-to-End Test

- [ ] Type in chat: "List my orders"
- [ ] Response appears with order data
- [ ] Audit Panel shows tool call entry
- [ ] Tool call shows: `listOrders` with 200 status

---

## 🎭 Demo Rehearsal (Task 02 - The Money Shot)

### Before Demo

- [ ] All 4 services running and healthy
- [ ] Dashboard shows 5 tools (no `cancelOrder` yet)
- [ ] IBM Bob IDE open and ready
- [ ] `OrderResource.java` file ready to open
- [ ] Prompt from `prompts/02-cancel-endpoint/prompt.md` copied

### Demo Steps (3 minutes)

**Minute 1: Show Current State**
- [ ] Show dashboard with 5 tools
- [ ] Show chat working: "List my orders"
- [ ] Point out: no cancel capability exists

**Minute 2: Bob Generates Code**
- [ ] Open `OrderResource.java` in Bob
- [ ] Paste cancel endpoint prompt
- [ ] Bob generates: method + validation + tests
- [ ] Accept changes
- [ ] Quarkus hot-reloads automatically

**Minute 3: Verify New Tool**
- [ ] Click "Refresh" in dashboard
- [ ] Point out: `cancelOrder` tool appears (green)
- [ ] Type in chat: "Cancel order 1001"
- [ ] Show: successful cancellation
- [ ] Show: audit entry with 200 status

### After Demo

- [ ] Export Bob session history
- [ ] Save screenshot of task consumption
- [ ] Document before/after diff
- [ ] Save to `bob_sessions/task-02-cancel-endpoint-history.md`

---

## 📊 Acceptance Criteria Validation

- [ ] **AC-1**: GET /orders returns 5 seeded orders
- [ ] **AC-2**: Chat "Create order" → new order created
- [ ] **AC-3**: Chat "Cancel order 1001" → status = CANCELLED
- [ ] **AC-4**: Add endpoint → refresh → tool appears
- [ ] **AC-5**: MCP call without JWT → 401 Unauthorized
- [ ] **AC-6**: 101 requests in 1 min → 429 Too Many Requests
- [ ] **AC-7**: Audit logs show masked emails (a***@example.com)
- [ ] **AC-8**: Tool call → audit entry appears immediately

---

## 🔧 Troubleshooting Quick Fixes

### Service Won't Start

```bash
# Check if port is in use
netstat -ano | findstr :8080  # Windows
lsof -i :8080                 # Linux/Mac

# Kill process if needed
taskkill /PID <pid> /F        # Windows
kill -9 <pid>                 # Linux/Mac
```

### watsonx Connection Failed

- [ ] Verify API key has no extra spaces
- [ ] Verify Project ID is correct
- [ ] Check IBM Cloud account status
- [ ] Test network connectivity to us-south.ml.cloud.ibm.com

### No Tools Showing

- [ ] Verify enterprise-service is running (port 8090)
- [ ] Check: http://localhost:8090/q/openapi returns JSON
- [ ] Click "Refresh" in Tools Panel
- [ ] Check mcp-server logs for errors

### Chat Not Responding

- [ ] Check browser console (F12) for errors
- [ ] Verify agent-service logs for errors
- [ ] Test direct API:
  ```bash
  curl -X POST http://localhost:8080/api/chat \
    -H "Content-Type: application/json" \
    -d '{"message":"Hello","sessionId":"test"}'
  ```

---

## 📝 Bob Task Execution Order

Execute in this sequence (see `prompts/BOB_TASKS.md` for full details):

### Priority 0 (Must Complete)

- [ ] **Task 01**: Scaffold enhancements (5 min)
- [ ] **Task 02**: 🎯 Cancel endpoint - THE DEMO (3 min)
- [ ] **Task 03**: Wire cancel into agent (3 min)

### Priority 1 (Strongly Recommended)

- [ ] **Task 04**: Scanner unit tests (5 min)
- [ ] **Task 05**: PII redactor hardening (5 min)
- [ ] **Task 06**: Retry logic (5 min)
- [ ] **Task 07**: Integration tests (5 min)

### Priority 2 (Nice to Have)

- [ ] **Task 08**: Tools panel UX improvements (5 min)
- [ ] **Task 09**: Health checks (5 min)
- [ ] **Task 10**: Chat export feature (5 min)

**Minimum for Judging**: 5 tasks (recommend completing all P0 + P1)

---

## 📦 Evidence Collection (For Judging)

### For Each Bob Task

- [ ] Take screenshot of Bob IDE before changes
- [ ] Take screenshot of Bob IDE after changes
- [ ] Export Bob session history (`.md` file)
- [ ] Take screenshot of task consumption summary
- [ ] Save all to `bob_sessions/task-XX-name-history.md`

### Final Submission Package

- [ ] All Bob session exports (minimum 5)
- [ ] All screenshots (before/after for each task)
- [ ] Demo video (optional but recommended)
- [ ] Updated `prompts/` with actual results
- [ ] Completed acceptance criteria checklist
- [ ] Working demo ready to present

---

## 🎯 Pre-Presentation Checklist

### 30 Minutes Before

- [ ] All services running and healthy
- [ ] Dashboard fully functional
- [ ] Bob IDE open and ready
- [ ] Prompts prepared and tested
- [ ] Demo script rehearsed (at least 2x)
- [ ] Backup plan if network fails
- [ ] Screenshots ready to show

### 5 Minutes Before

- [ ] Clear browser cache
- [ ] Restart all services (fresh state)
- [ ] Test end-to-end flow once
- [ ] Close unnecessary applications
- [ ] Silence notifications
- [ ] Have backup terminal ready

### During Presentation

- [ ] Speak clearly and confidently
- [ ] Show the problem first (no cancel tool)
- [ ] Show Bob solving it (generate code)
- [ ] Show the result (tool appears, works)
- [ ] Highlight security features
- [ ] Show audit trail
- [ ] Answer questions confidently

---

## 🏆 Success Indicators

Your setup is ready when:

✅ All 4 services start without errors  
✅ Dashboard loads with 3 panels visible  
✅ Tools Panel shows 5-6 tools  
✅ Chat responds to "List my orders"  
✅ Audit Panel shows tool call entries  
✅ Bob can generate code in <3 minutes  
✅ New tools appear after refresh  
✅ All acceptance criteria pass  
✅ Evidence collected for judging  

---

## 📞 Quick Reference URLs

| Service | URL | Purpose |
|---------|-----|---------|
| Dashboard | http://localhost:5173 | Main UI |
| Agent API | http://localhost:8080/api/chat | Chat endpoint |
| MCP Server | http://localhost:9080/mcp/tools/list | Tool registry |
| Enterprise API | http://localhost:8090/orders | Order data |
| OpenAPI Spec | http://localhost:8090/q/openapi | API documentation |
| Swagger UI | http://localhost:8090/q/swagger-ui | API explorer |

---

**Ready to start? Begin with the "Pre-Demo Setup" section! 🚀**