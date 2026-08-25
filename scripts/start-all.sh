#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
BACKEND_DIR="$ROOT_DIR/agentbridge-backend"
LOGS_DIR="$ROOT_DIR/logs"

mkdir -p "$LOGS_DIR"

# Load .env and export every variable so child Maven processes inherit them.
# Also write a .env copy into each service directory so Quarkus dev-mode
# picks it up when started in its own terminal (Quarkus reads .env from CWD).
if [ -f "$ROOT_DIR/.env" ]; then
    set -a
    source "$ROOT_DIR/.env"
    set +a
    cp "$ROOT_DIR/.env" "$BACKEND_DIR/enterprise-service/.env"
    cp "$ROOT_DIR/.env" "$BACKEND_DIR/agent-service/.env"
    # Liberty reads env from the shell, not .env files — already exported above
else
    echo "⚠️  No .env file found at $ROOT_DIR/.env"
    echo "   Copy .env.example to .env and set MCP_SERVICE_TOKEN."
    echo "   LLM API keys are pasted in the dashboard (not in .env)."
    echo "   Services will start with built-in defaults (dev-service-token)."
fi

echo "═══ AgentBridge — Starting All Services ═══"

# ── 1. enterprise-service ────────────────────────────────────────────────────
echo "▶ Starting enterprise-service on :8090..."
cd "$BACKEND_DIR/enterprise-service"
mvn quarkus:dev -Ddebug=false > "$LOGS_DIR/enterprise-service.log" 2>&1 &
ENTERPRISE_PID=$!
echo "  PID: $ENTERPRISE_PID  →  tail -f $LOGS_DIR/enterprise-service.log"

echo "  Waiting for enterprise-service (up to 60s)..."
for i in {1..30}; do
    if curl -sf -H "X-Service-Token: ${MCP_SERVICE_TOKEN:-dev-service-token}" \
        http://localhost:8090/orders > /dev/null 2>&1; then
        echo "  ✅ enterprise-service ready"
        break
    fi
    if [ "$i" -eq 30 ]; then
        echo "  ❌ enterprise-service did not start. Check $LOGS_DIR/enterprise-service.log"
        exit 1
    fi
    sleep 2
done

# ── 2. mcp-server ─────────────────────────────────────────────────────────────
echo "▶ Starting mcp-server on :9080..."
cd "$BACKEND_DIR/mcp-server"
mvn liberty:dev > "$LOGS_DIR/mcp-server.log" 2>&1 &
MCP_PID=$!
echo "  PID: $MCP_PID  →  tail -f $LOGS_DIR/mcp-server.log"

echo "  Waiting for mcp-server (up to 120s)..."
for i in {1..40}; do
    if curl -sf -X POST http://localhost:9080/mcp/tools/list \
        -H "Authorization: Bearer test" \
        -H "Content-Type: application/json" > /dev/null 2>&1; then
        echo "  ✅ mcp-server ready"
        break
    fi
    if [ "$i" -eq 40 ]; then
        echo "  ❌ mcp-server did not start. Check $LOGS_DIR/mcp-server.log"
        exit 1
    fi
    sleep 3
done

# Auto-refresh: scanner reads enterprise-service OpenAPI and registers tools
echo "▶ Registering MCP tools from enterprise OpenAPI..."
REFRESH=$(curl -sf -X POST http://localhost:9080/mcp/refresh \
    -H "Authorization: Bearer test" \
    -H "Content-Type: application/json" 2>/dev/null || echo '{"error":"refresh failed"}')
echo "  $REFRESH"

# ── 3. agent-service ──────────────────────────────────────────────────────────
echo "▶ Starting agent-service on :8081..."
cd "$BACKEND_DIR/agent-service"
mvn quarkus:dev -Ddebug=false > "$LOGS_DIR/agent-service.log" 2>&1 &
AGENT_PID=$!
echo "  PID: $AGENT_PID  →  tail -f $LOGS_DIR/agent-service.log"

echo "  Waiting for agent-service (up to 60s)..."
for i in {1..30}; do
    if curl -sf http://localhost:8081/q/health/live > /dev/null 2>&1; then
        echo "  ✅ agent-service ready"
        break
    fi
    if [ "$i" -eq 30 ]; then
        echo "  ❌ agent-service did not start. Check $LOGS_DIR/agent-service.log"
        exit 1
    fi
    sleep 2
done

echo ""
echo "═══════════════════════════════════════════"
echo "  All services running — open the frontend"
echo "═══════════════════════════════════════════"
echo ""
echo "  Enterprise Service : http://localhost:8090/q/swagger-ui"
echo "  MCP Server         : http://localhost:9080/mcp/tools/list (POST)"
echo "  MCP Audit          : http://localhost:9080/mcp/audit  (GET)"
echo "  Agent Service      : http://localhost:8081/q/swagger-ui"
echo ""
echo "  ➡  Start the frontend in a new terminal:"
echo "     cd agentbridge-frontend/dashboard && npm run dev"
echo "     Then open: http://localhost:5173"
echo "     Paste your OpenAI-compatible API key in the Chat panel before chatting."
echo ""
echo "  Logs (live tail):"
echo "     tail -f $LOGS_DIR/enterprise-service.log"
echo "     tail -f $LOGS_DIR/mcp-server.log"
echo "     tail -f $LOGS_DIR/agent-service.log"
echo ""
echo "Press Ctrl+C to stop all services"

trap "echo ''; echo 'Stopping all services...'; kill $ENTERPRISE_PID $MCP_PID $AGENT_PID 2>/dev/null; wait 2>/dev/null; echo 'Done.'" EXIT
wait
