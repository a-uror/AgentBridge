#!/bin/bash
export $(cat "$(dirname "$0")/../.env" | xargs)
JWT="test"

echo "═══ Rate Limit Demo ═══"
echo "Firing 120 parallel requests to /mcp/tools/list..."
echo ""

for i in $(seq 1 120); do
  curl -so /dev/null -w "Request $i: %{http_code}\n" -X POST \
    http://localhost:9080/mcp/tools/list \
    -H "Authorization: Bearer $JWT" \
    -H "Content-Type: application/json" &
done
wait | grep "429" | head -5

echo ""
echo "Checking for 429 responses..."
RESULTS=$(for i in $(seq 1 120); do
  curl -so /dev/null -w "%{http_code}\n" -X POST \
    http://localhost:9080/mcp/tools/list \
    -H "Authorization: Bearer $JWT" \
    -H "Content-Type: application/json" &
done
wait)

COUNT_429=$(echo "$RESULTS" | grep -c "429" || true)
COUNT_200=$(echo "$RESULTS" | grep -c "200" || true)
echo "  200 responses: $COUNT_200"
echo "  429 responses: $COUNT_429"
[ "$COUNT_429" -gt "0" ] && echo "  ✅ Rate limit working" || echo "  ❌ Rate limit NOT triggered"
echo ""
echo "═══ Done ═══"
