# Bob Task 02 — Add POST /orders/{id}/cancel (THE DEMO MOMENT)

## Context
This is the live hackathon demo. Run this in Bob IDE while judges are watching.
The goal: Bob generates a new endpoint → scanner auto-discovers it → AI agent can use it.
Total elapsed time target: under 3 minutes from Bob prompt to "Cancel order 1001" working in chat.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/OrderResource.java`
- `agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/Order.java`

## Bob Prompt (copy-paste exactly)

```
Add a POST /orders/{id}/cancel endpoint to OrderResource.java that:
1. Looks up the order by ID — returns 404 with an error body if not found
2. Rejects cancellation if the order is already SHIPPED or DELIVERED — returns 409 Conflict with message "Cannot cancel order in status: <status>"
3. Rejects cancellation if the order is already CANCELLED — returns 409 Conflict
4. Uses the @Version field on Order for optimistic locking — wrap in a try/catch for OptimisticLockException and return 409 with message "Order was modified concurrently, please retry"
5. Sets order.status = OrderStatus.CANCELLED and persists it in a @Transactional method
6. Returns 200 OK with the updated Order entity
7. Adds full OpenAPI @Operation, @Parameter, and @APIResponse annotations (200, 404, 409)
8. Adds a corresponding test method cancelOrder_success() and cancelOrder_alreadyShipped_returns409() to OrderResourceTest
```

## Expected Bob Output
- New method `cancelOrder(@PathParam("id") Long id)` in OrderResource.java
- Guard conditions for SHIPPED/DELIVERED/CANCELLED states
- Optimistic lock exception handler
- 2 new test methods

## Demo Script After Bob Completes
1. Accept Bob's diff
2. Quarkus hot-reloads enterprise-service (< 5 seconds)
3. Click "Refresh" in the dashboard Tools panel
4. Watch the new `cancelOrder` tool card appear with green highlight
5. Type in chat: "Cancel order 1001"
6. Show the Audit panel entry confirming success
7. Say: "One new feature, fully secured and agent-ready — powered by IBM Bob"

## Before (save this before running the prompt)
Save current `OrderResource.java` as `prompts/02-cancel-endpoint/before/OrderResource.java`

## After (save Bob's output here)
Save updated `OrderResource.java` as `prompts/02-cancel-endpoint/after/OrderResource.java`
