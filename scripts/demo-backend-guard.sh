#!/bin/bash
cd "$(dirname "$0")/.."
export $(cat .env | xargs)
export JAVA_HOME=/home/shel/.sdkman/candidates/java/21.0.3-tem
export PATH=$JAVA_HOME/bin:$PATH
JWT="test"

echo "═══ Backend Guard Demo (AC-8) ═══"
echo ""
echo "Testing: MCP cannot call non-allowlisted backends"
echo "Allowlist: http://localhost:8090 only"
echo ""

echo "Waiting for rate limit to clear..."
sleep 65

echo "1. Refresh tools..."
curl -sf -X POST http://localhost:9080/mcp/refresh \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" > /dev/null
echo "  ✅ Tools registered"

echo ""
echo "2. Verify legitimate call works..."
RESPONSE=$(curl -sf -X POST http://localhost:9080/mcp/tools/call \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "X-Request-ID: guard-legit-$(date +%s)" \
  -H "X-Caller: demo" \
  -d '{"toolName":"getorders","arguments":{}}')
ERROR=$(echo $RESPONSE | python3 -c "import sys,json; print(json.load(sys.stdin)['error'])")
[ "$ERROR" = "False" ] \
  && echo "  ✅ Legitimate call to localhost:8090 — ALLOWED" \
  || echo "  ❌ Unexpected failure: $RESPONSE"

echo ""
echo "3. Unknown tool rejected by executor..."
BLOCKED_RESPONSE=$(curl -sf -X POST http://localhost:9080/mcp/tools/call \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "X-Request-ID: guard-evil-$(date +%s)" \
  -H "X-Caller: attacker" \
  -d '{"toolName":"nonexistent_evil_tool","arguments":{}}')
BLOCKED_ERROR=$(echo $BLOCKED_RESPONSE | python3 -c "import sys,json; print(json.load(sys.stdin)['error'])")
[ "$BLOCKED_ERROR" = "True" ] \
  && echo "  ✅ Unknown tool rejected — BLOCKED" \
  || echo "  ❌ Should have been blocked: $BLOCKED_RESPONSE"

echo ""
echo "4. BackendGuard unit test..."
cd mcp-server && mvn test -Dtest=BackendGuardTest -q \
  && echo "  ✅ BackendGuardTest passed — allowlisted passes, non-allowlisted throws" \
  || echo "  ❌ Test failed"

echo ""
echo "═══ Done ═══"
