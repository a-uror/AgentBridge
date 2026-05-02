# Bob Task 04 — Unit Tests for Scanner Module

## Context
The scanner is the core "bridge" mechanism. Tests prove it correctly derives
tool names from OpenAPI paths — judges can run `mvn test` and see green.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/scanner/src/main/java/com/agentbridge/scanner/McpToolGenerator.java`

## Bob Prompt

```
Generate a JUnit 5 test class McpToolGeneratorTest for McpToolGenerator.
Place it at: scanner/src/test/java/com/agentbridge/scanner/McpToolGeneratorTest.java

Tests to include:
1. deriveToolName("GET", "/orders", null) → "listOrders"
2. deriveToolName("GET", "/orders/{id}", null) → "getOrder"
3. deriveToolName("POST", "/orders", null) → "createOrder"
4. deriveToolName("PUT", "/orders/{id}", null) → "updateOrder"
5. deriveToolName("DELETE", "/orders/{id}", null) → "deleteOrder"
6. deriveToolName("POST", "/orders/{id}/cancel", null) → "cancelOrder"
7. deriveToolName("GET", "/customers", null) → "listCustomers"
8. singular("orders") → "order"
9. singular("categories") → "category"
10. generate() with a null paths OpenAPI object returns an empty list without throwing
11. generate() with two paths produces exactly 2 tool definitions
12. Tool names from operationId override path-derived names

Use AssertJ assertThat(). Add a helper buildMinimalOperation(String summary) for creating test operations.
```

## Before / After
Save new `McpToolGeneratorTest.java` to `prompts/04-scanner-tests/after/`
