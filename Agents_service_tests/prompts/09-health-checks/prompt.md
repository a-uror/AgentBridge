# Bob Task 09 — MicroProfile Health Checks

## Context
Production-readiness signal to judges. The /health/ready endpoint gives the dashboard
something concrete to poll on startup, and shows Liberty + MicroProfile integration depth.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/McpToolRegistry.java`

## Bob Prompt

```
Add two MicroProfile Health check classes to the mcp-server module:

1. McpServerReadinessCheck.java at com.agentbridge.mcp.health
   Annotations: @ApplicationScoped, @Readiness
   Implements HealthCheck
   Logic:
   - @Inject McpToolRegistry registry
   - If registry.size() == 0: return HealthCheckResponse.named("mcp-tool-registry").down().withData("reason", "No tools registered - enterprise-service may not be running").build()
   - If registry.getLastRefreshed() != null and it was more than 10 minutes ago: return down with reason "Registry stale"  
   - Otherwise return HealthCheckResponse.named("mcp-tool-registry").up().withData("toolCount", registry.size()).withData("lastRefreshed", registry.getLastRefreshed().toString()).build()

2. McpServerLivenessCheck.java at com.agentbridge.mcp.health
   Annotations: @ApplicationScoped, @Liveness
   Implements HealthCheck
   Logic:
   - Always UP
   - Include withData("uptimeMs", ManagementFactory.getRuntimeMXBean().getUptime())
   - Include withData("service", "mcp-server")
```

## Before / After
New files only. Save to `prompts/09-health-checks/after/`
