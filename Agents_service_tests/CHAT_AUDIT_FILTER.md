# Chat Audit Filter

## Overview

The `ChatAuditFilter` is a JAX-RS filter that automatically logs structured audit entries for all chat requests to the agent-service. This enables monitoring, analytics, and troubleshooting without requiring code changes to the chat endpoint.

## Features

- ✅ **Automatic Auditing**: No code changes needed in ChatResource
- ✅ **Structured Logging**: Easy to parse by log aggregators (Splunk, ELK, CloudWatch)
- ✅ **Performance Tracking**: Records processing duration for each request
- ✅ **Tool Usage Detection**: Identifies when MCP tools were invoked
- ✅ **Message Truncation**: Limits logged message length to 200 characters
- ✅ **Session Tracking**: Associates requests with user sessions

## Log Format

Each chat request generates one structured log line:

```
[AUDIT] sessionId={session} message="{truncated_message}" status={http_status} durationMs={duration} toolsUsed={true|false}
```

### Example Log Entries

```log
2024-01-16 10:23:45 INFO  [AUDIT] sessionId=user-abc123 message="List all my orders" status=200 durationMs=1234 toolsUsed=true
2024-01-16 10:24:12 INFO  [AUDIT] sessionId=user-abc123 message="Cancel order 1001" status=200 durationMs=2456 toolsUsed=true
2024-01-16 10:25:03 INFO  [AUDIT] sessionId=default-session message="Hello, who are you?" status=200 durationMs=567 toolsUsed=false
2024-01-16 10:26:45 INFO  [AUDIT] sessionId=user-xyz789 message="Create an order for 5 Premium Widgets at $99.99 for customer Alice Smith" status=200 durationMs=3421 toolsUsed=true
```

## Captured Fields

| Field | Description | Example |
|-------|-------------|---------|
| `sessionId` | User session identifier (or "default-session") | `user-abc123` |
| `message` | User's message (truncated to 200 chars) | `"List all my orders"` |
| `status` | HTTP response status code | `200`, `400`, `500` |
| `durationMs` | Processing time in milliseconds | `1234` |
| `toolsUsed` | Whether MCP tools were invoked | `true`, `false` |

## How It Works

### Request Phase (ContainerRequestFilter)

1. Filter intercepts POST /api/chat requests
2. Records start timestamp
3. Extracts and caches:
   - Session ID from request body
   - User message (first 200 characters)
4. Preserves request body for downstream processing

### Response Phase (ContainerResponseFilter)

1. Calculates processing duration
2. Extracts HTTP status code
3. Detects tool usage from ChatResponse
4. Logs structured audit entry

## Configuration

### Enable/Disable Auditing

The filter is automatically enabled via the `@Provider` annotation. To disable:

```java
// Option 1: Remove @Provider annotation
// Option 2: Add conditional logic in shouldAudit()
private boolean shouldAudit(ContainerRequestContext requestContext) {
    if (!auditEnabled) return false;
    // ... existing logic
}
```

### Adjust Message Truncation

Change the `MAX_MESSAGE_LENGTH` constant:

```java
/** Maximum characters to log from the user message. */
private static final int MAX_MESSAGE_LENGTH = 200; // Change to 500, 1000, etc.
```

### Filter Priority

The filter runs at priority 1000 (after authentication/authorization):

```java
@Priority(1000)
public class ChatAuditFilter implements ContainerRequestFilter, ContainerResponseFilter {
```

## Log Aggregation Examples

### Splunk Query

```spl
index=agentbridge source=agent-service.log "[AUDIT]"
| rex field=_raw "sessionId=(?<sessionId>\S+)"
| rex field=_raw "status=(?<status>\d+)"
| rex field=_raw "durationMs=(?<duration>\d+)"
| rex field=_raw "toolsUsed=(?<toolsUsed>\w+)"
| stats avg(duration) as avg_duration, count by sessionId, toolsUsed
```

### ELK (Elasticsearch) Query

```json
{
  "query": {
    "bool": {
      "must": [
        { "match": { "message": "[AUDIT]" } },
        { "range": { "durationMs": { "gte": 1000 } } }
      ]
    }
  },
  "aggs": {
    "avg_duration": { "avg": { "field": "durationMs" } },
    "tool_usage": { "terms": { "field": "toolsUsed" } }
  }
}
```

### CloudWatch Insights Query

```
fields @timestamp, sessionId, status, durationMs, toolsUsed
| filter @message like /\[AUDIT\]/
| stats avg(durationMs) as avg_duration, count(*) as request_count by sessionId
| sort avg_duration desc
```

## Monitoring Use Cases

### 1. Performance Monitoring

Track average response times by session:

```bash
# Extract duration metrics
grep "\[AUDIT\]" agent-service.log | \
  awk '{print $NF}' | \
  sed 's/durationMs=//' | \
  awk '{sum+=$1; count++} END {print "Avg:", sum/count, "ms"}'
```

### 2. Tool Usage Analytics

Count how often tools are used:

```bash
# Count tool usage
grep "\[AUDIT\]" agent-service.log | \
  grep -o "toolsUsed=[a-z]*" | \
  sort | uniq -c
```

### 3. Error Rate Tracking

Monitor failed requests:

```bash
# Count errors by status code
grep "\[AUDIT\]" agent-service.log | \
  grep -o "status=[0-9]*" | \
  sort | uniq -c
```

### 4. Session Activity

Track requests per session:

```bash
# Top active sessions
grep "\[AUDIT\]" agent-service.log | \
  grep -o "sessionId=[^ ]*" | \
  sort | uniq -c | sort -rn | head -10
```

## Testing

### Manual Test

```powershell
# Send a test chat request
$body = @{
    message = "Test audit logging"
    sessionId = "test-session-001"
} | ConvertTo-Json

Invoke-RestMethod -Uri http://localhost:8081/api/chat `
    -Method POST `
    -ContentType "application/json" `
    -Body $body

# Check logs for audit entry
# Expected: [AUDIT] sessionId=test-session-001 message="Test audit logging" status=200 durationMs=XXX toolsUsed=true/false
```

### Automated Test

Run the test suite:

```bash
cd agentbridge-backend/agent-service
mvn test -Dtest=ChatAuditFilterTest
```

## Integration with Existing Systems

### Prometheus Metrics (Future Enhancement)

```java
@Inject
MeterRegistry registry;

private void recordMetrics(String sessionId, int status, long duration, boolean toolsUsed) {
    registry.counter("chat.requests.total",
        "session", sessionId,
        "status", String.valueOf(status),
        "tools_used", String.valueOf(toolsUsed)
    ).increment();
    
    registry.timer("chat.duration",
        "session", sessionId
    ).record(Duration.ofMillis(duration));
}
```

### Custom Audit Database (Future Enhancement)

```java
@Inject
AuditRepository auditRepo;

private void persistAudit(String sessionId, String message, int status, long duration) {
    AuditEntry entry = new AuditEntry();
    entry.setSessionId(sessionId);
    entry.setMessage(message);
    entry.setStatus(status);
    entry.setDurationMs(duration);
    entry.setTimestamp(Instant.now());
    
    auditRepo.persist(entry);
}
```

## Troubleshooting

### Issue: No audit logs appearing

**Solution:**
1. Check log level is set to INFO or lower:
   ```properties
   # application.properties
   quarkus.log.level=INFO
   quarkus.log.category."com.agentbridge.agent.filter".level=INFO
   ```

2. Verify filter is registered:
   ```bash
   # Check Quarkus startup logs for:
   # "Installed features: [..., resteasy-reactive, ...]"
   ```

### Issue: Audit logs missing fields

**Solution:**
- Ensure request body is valid JSON
- Check for exceptions in filter (logged as WARN)
- Verify ChatResponse structure matches expected format

### Issue: Performance impact

**Solution:**
- The filter adds minimal overhead (~1-5ms per request)
- If needed, disable for health checks (already implemented)
- Consider async logging for high-throughput scenarios

## Best Practices

1. **Log Rotation**: Configure log rotation to prevent disk space issues
   ```properties
   quarkus.log.file.enable=true
   quarkus.log.file.path=/var/log/agent-service.log
   quarkus.log.file.rotation.max-file-size=10M
   quarkus.log.file.rotation.max-backup-index=5
   ```

2. **PII Protection**: The filter already truncates messages to 200 chars. For additional PII protection, add redaction:
   ```java
   private String redactPii(String message) {
       return message.replaceAll("\\b\\d{3}-\\d{2}-\\d{4}\\b", "***-**-****"); // SSN
   }
   ```

3. **Structured Logging**: Use JSON format for easier parsing:
   ```properties
   quarkus.log.console.json=true
   ```

4. **Monitoring Alerts**: Set up alerts for:
   - Average duration > 5000ms
   - Error rate > 5%
   - Tool usage rate drops to 0% (may indicate MCP server issues)

## Related Documentation

- [AGENT_SERVICE_TEST_PLAN.md](../../../AGENT_SERVICE_TEST_PLAN.md) - Comprehensive testing guide
- [ChatResource.java](../main/java/com/agentbridge/agent/ChatResource.java) - Chat endpoint implementation
- [Quarkus Logging Guide](https://quarkus.io/guides/logging) - Official Quarkus logging documentation