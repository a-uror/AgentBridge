# Bob Task 06 — Add Retry Logic to McpToolExecutor

## Context
Demo reliability: if enterprise-service briefly hiccups, the tool call retries automatically
instead of showing an error in the chat. Judges see resilient, production-minded code.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/McpToolExecutor.java`

## Bob Prompt

```
Improve McpToolExecutor with retry resilience:

1. Add a private method retryWithBackoff(Supplier<String> operation, int maxRetries) that:
   - Attempts the operation up to maxRetries times
   - Waits 200ms, 400ms, 800ms (exponential backoff) between attempts using Thread.sleep()
   - Only retries on IOException — NOT on BadRequestException or NotFoundException (those are caller errors)
   - Logs each retry with attempt number and wait time at WARN level
   - After exhausting retries, throws RuntimeException wrapping the last IOException

2. Wrap the sendRequest() call in execute() with retryWithBackoff(..., maxRetries)

3. Add a @ConfigProperty field:
   @ConfigProperty(name = "agentbridge.executor.max-retries", defaultValue = "3")
   int maxRetries;

4. Handle InterruptedException in the retry loop: call Thread.currentThread().interrupt() and rethrow as RuntimeException
```

## Before / After
Save files to `prompts/06-retry-logic/before/` and `after/`
