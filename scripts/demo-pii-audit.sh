#!/bin/bash
export $(cat "$(dirname "$0")/../.env" | xargs)
JWT="test"

echo "═══ PII Redaction + Audit Demo ═══"

echo "1. Refreshing tools..."
curl -sf -X POST http://localhost:9080/mcp/refresh \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" > /dev/null
echo "  ✅ Tools registered"

echo "2. Making tool call with email as caller (PII)..."
curl -sf -X POST http://localhost:9080/mcp/tools/call \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "X-Request-ID: pii-demo-$(date +%s)" \
  -H "X-Caller: alice@example.com" \
  -d '{"toolName":"listOrders","arguments":{}}' > /dev/null
echo "  ✅ Tool called with alice@example.com as caller"

echo "3. Checking audit log..."
AUDIT=$(curl -sf http://localhost:9080/mcp/audit \
  -H "Authorization: Bearer $JWT")
echo "$AUDIT" | python3 -m json.tool

echo ""
REDACTED=$(echo "$AUDIT" | python3 -c \
  "import sys,json; entries=json.load(sys.stdin); print(entries[-1]['caller'])")
[ "$REDACTED" = "[EMAIL]" ] \
  && echo "  ✅ PII redacted — caller shows: $REDACTED" \
  || echo "  ❌ PII NOT redacted — caller shows: $REDACTED"

echo ""
echo "═══ Done ═══"
