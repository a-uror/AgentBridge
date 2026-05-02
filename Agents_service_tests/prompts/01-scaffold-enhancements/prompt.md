# Bob Task 01 — Scaffold Enterprise Service Enhancements

## Context
First Bob session. Establishes that Bob is used from the very beginning of development,
not just for the demo moment. Shows Bob can add finders, indexes, endpoints, and tests.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/Order.java`
- `agentbridge-backend/enterprise-service/src/main/java/com/agentbridge/enterprise/OrderResource.java`

## Bob Prompt

```
Review the Order entity and OrderResource in this package.
Add the following improvements:
1. Add a @NamedQuery annotation on Order for finding by customerEmail efficiently
2. Add an @Index annotation on the orders table for the status column (speeds up filter queries)
3. Add a GET /orders/customer/{email} endpoint to OrderResource that returns all orders for a customer by email, with @Operation and @APIResponse annotations
4. Add a unit test class OrderResourceTest that tests listOrders(), getOrder(), createOrder(), and the new findByCustomerEmail endpoint using @QuarkusTest and REST-assured
```

## Expected Bob Output
- Updated `Order.java` with @NamedQuery and @Index
- New endpoint in `OrderResource.java`
- New file `OrderResourceTest.java`

## Before / After
Save files to `prompts/01-scaffold-enhancements/before/` and `after/`
