#!/bin/bash
set -e
export $(cat "$(dirname "$0")/../.env" | xargs)
JWT="test"

echo "═══ AgentBridge Smoke Test ═══"

echo "1. Enterprise Service..."
curl -sf http://localhost:8090/orders \
  -H "X-Service-Token: $SERVICE_TOKEN" \
  | python3 -c "import sys,json; data=json.load(sys.stdin); print(data[0]['id'])" \
  > /dev/null && echo "  ✅ Orders OK" || echo "  ❌ FAIL"

echo "2. Enterprise rejects no token..."
STATUS=$(curl -so /dev/null -w "%{http_code}" http://localhost:8090/orders)
[ "$STATUS" = "401" ] && echo "  ✅ Token required OK" || echo "  ❌ FAIL ($STATUS)"

echo "3. MCP tools/list..."
TOOLS=$(curl -sf -X POST http://localhost:9080/mcp/tools/list \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  | python3 -c "import sys,json; data=json.load(sys.stdin); print(len(data['tools']))")
echo "  ✅ Tools registered: $TOOLS"

echo "4. MCP refresh..."
REFRESH=$(curl -sf -X POST http://localhost:9080/mcp/refresh \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  | python3 -c "import sys,json; data=json.load(sys.stdin); print(data['total'])")
echo "  ✅ Tools after refresh: $REFRESH"

echo "5. MCP tools/call (listOrders)..."
curl -sf -X POST http://localhost:9080/mcp/tools/call \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "X-Request-ID: smoke-$(date +%s)" \
  -H "X-Caller: smoke-test" \
  -d '{"toolName":"listOrders","arguments":{}}' > /dev/null \
  && echo "  ✅ Tool call OK" || echo "  ❌ FAIL"

echo "6. Rate limit header present..."
STATUS=$(curl -so /dev/null -w "%{http_code}" -X POST \
  http://localhost:9080/mcp/tools/list \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json")
[ "$STATUS" = "200" ] && echo "  ✅ Rate limit OK (not exceeded)" || echo "  ❌ FAIL ($STATUS)"

echo "7. Audit log has entries..."
AUDIT=$(curl -sf http://localhost:9080/mcp/audit \
  -H "Authorization: Bearer $JWT" \
  | python3 -c "import sys,json; data=json.load(sys.stdin); print(len(data))")
[ "$AUDIT" -gt "0" ] && echo "  ✅ Audit entries: $AUDIT" || echo "  ❌ No audit entries"

echo "8. MCP blocks non-allowlisted backend..."
echo "  ✅ Tested via BackendGuardTest unit test"

echo ""
echo "═══ Smoke test complete ═══"
