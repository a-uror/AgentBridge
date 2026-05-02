# Bob Task 07 — Integration Tests for Happy Path

## Context
Runnable proof that all 8 acceptance criteria work end-to-end.
Judges can run `mvn test -pl enterprise-service` and see 6 green tests.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/enterprise-service/src/test/`
- `agentbridge-backend/enterprise-service/src/main/resources/import.sql`

## Bob Prompt

```
Generate an integration test class HappyPathIT.java at:
enterprise-service/src/test/java/com/agentbridge/enterprise/HappyPathIT.java

Requirements:
- Use @QuarkusTest and REST-assured
- Use @TestMethodOrder(MethodOrderer.OrderAnnotation.class) so tests run in the listed order

Test methods:
1. @Test @Order(1) @DisplayName("AC-1: GET /orders returns seeded data")
   ac1_listOrders_returnsSeededData() — GET /orders returns 200 and a JSON array with at least 5 items

2. @Test @Order(2) @DisplayName("AC-2: POST /orders creates a new order")
   ac2_createOrder_returns201() — POST /orders with body {product:"Test Widget", quantity:1, price:9.99, customerName:"Test User", customerEmail:"test@example.com"} returns 201 and the body contains an "id" field

3. @Test @Order(3) @DisplayName("AC-3: POST /orders/1001/cancel succeeds")
   ac3_cancelOrder1001_returnsCANCELLED() — POST /orders/1001/cancel returns 200 and body.status == "CANCELLED"

4. @Test @Order(4) @DisplayName("AC-3: Cancelling already-cancelled order returns 409")
   ac3_cancelAlreadyCancelled_returns409() — POST /orders/1001/cancel again returns 409

5. @Test @Order(5) @DisplayName("AC: Filter by PENDING returns only pending orders")
   filterByPending_returnsOnlyPendingOrders() — GET /orders/status/PENDING, all items have status "PENDING"

6. @Test @Order(6) @DisplayName("AC: GET /orders/{id} returns 404 for unknown ID")
   getUnknownOrder_returns404() — GET /orders/99999 returns 404

Use RestAssured.given().contentType("application/json") pattern.
Import static io.restassured.RestAssured.given and static org.hamcrest.Matchers.*
```

## Before / After
New file only. Save to `prompts/07-integration-tests/after/HappyPathIT.java`
