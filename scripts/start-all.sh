#!/bin/bash
set -e

# Load environment variables
export $(cat "$(dirname "$0")/../.env" | xargs)

echo "═══ AgentBridge — Starting All Services ═══"

# Start enterprise-service in background
echo "▶ Starting enterprise-service on :8090..."
cd "$(dirname "$0")/../enterprise-service"
mvn quarkus:dev -Ddebug=false > ../logs/enterprise-service.log 2>&1 &
ENTERPRISE_PID=$!
echo "  PID: $ENTERPRISE_PID"

# Wait for enterprise-service to be ready
echo "  Waiting for enterprise-service..."
for i in {1..30}; do
    if curl -sf -H "X-Service-Token: $SERVICE_TOKEN" \
        http://localhost:8090/orders > /dev/null 2>&1; then
        echo "  ✅ enterprise-service ready"
        break
    fi
    sleep 2
done

# Start mcp-server in background
echo "▶ Starting mcp-server on :9080..."
cd "$(dirname "$0")/../mcp-server"
export JAVA_HOME=$(dirname $(dirname $(readlink -f $(which java))))
mvn liberty:dev > ../logs/mcp-server.log 2>&1 &
MCP_PID=$!
echo "  PID: $MCP_PID"

# Wait for mcp-server to be ready
echo "  Waiting for mcp-server..."
for i in {1..40}; do
    if curl -sf -X POST http://localhost:9080/mcp/tools/list \
        -H "Authorization: Bearer test" \
        -H "Content-Type: application/json" > /dev/null 2>&1; then
        echo "  ✅ mcp-server ready"
        break
    fi
    sleep 3
done

# Auto-refresh tools on startup
echo "▶ Refreshing MCP tools from enterprise OpenAPI..."
REFRESH=$(curl -sf -X POST http://localhost:9080/mcp/refresh \
    -H "Authorization: Bearer test" \
    -H "Content-Type: application/json")
echo "  $REFRESH"
echo "  ✅ Tools registered"

echo ""
echo "═══ All services running ═══"
echo "  Enterprise Service : http://localhost:8090"
echo "  Enterprise OpenAPI : http://localhost:8090/q/swagger-ui"
echo "  MCP Server         : http://localhost:9080"
echo "  MCP Tools List     : POST http://localhost:9080/mcp/tools/list"
echo "  MCP Audit          : GET  http://localhost:9080/mcp/audit"
echo ""
echo "  Logs: logs/enterprise-service.log"
echo "        logs/mcp-server.log"
echo ""
echo "Press Ctrl+C to stop all services"

# Keep script alive and kill children on exit
trap "echo 'Stopping...'; kill $ENTERPRISE_PID $MCP_PID 2>/dev/null" EXIT
wait
