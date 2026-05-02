# Bob Task 03 — Wire cancelOrder into AI Agent

## Context
Run immediately after Task 02. The cancel endpoint now exists on enterprise-service
and the scanner has registered it as the "cancelOrder" MCP tool. Now Bob adds the
matching @Tool method in the agent-service so LangChain4j can select it.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/agent-service/src/main/java/com/agentbridge/agent/McpToolService.java`
- `agentbridge-backend/agent-service/src/main/java/com/agentbridge/agent/AgentBridgeAssistant.java`

## Bob Prompt

```
The enterprise-service now has a POST /orders/{id}/cancel endpoint registered
as the "cancelOrder" MCP tool in the mcp-server registry.

1. Add a cancelOrder(long id) method to McpToolService.java annotated with @Tool.
   Description: "Cancel an order by its numeric ID. Use when the user says cancel, void, or remove an order. Requires the order's numeric ID."
   Call mcpServerClient.callTool() with toolName "cancelOrder" and Map.of("id", id).
   Use UUID.randomUUID().toString() for X-Request-ID.
   Return formatResponse(response).

2. Update the @SystemMessage in AgentBridgeAssistant.java to add a rule:
   "When asked to cancel an order, always confirm the order ID before calling cancelOrder, unless the ID is explicitly stated."
```

## Expected Bob Output
- New `cancelOrder(long id)` method in McpToolService.java
- Updated system prompt in AgentBridgeAssistant.java

## Before / After
Save files to `prompts/03-cancel-mcp-tool/before/` and `after/`
