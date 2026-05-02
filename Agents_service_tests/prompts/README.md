# IBM Bob Prompt Logs

This folder contains the IBM Bob task session reports and prompt logs required for hackathon judging.

## Requirements

Per the hackathon guide:
- Each team member must export all relevant Bob task session reports
- Reports must include screenshots of task session consumption summaries
- Export task history as markdown files
- Minimum: 5 meaningful Bob interactions with before/after diffs

## Folder Structure

```
prompts/
├── README.md                          (this file)
├── 01-scaffold-enterprise-service/
│   ├── prompt.md                      (the Bob prompt used)
│   ├── before/                        (code state before Bob)
│   └── after/                         (code state after Bob)
├── 02-add-cancel-endpoint/            (the live demo moment)
│   ├── prompt.md
│   ├── before/OrderResource.java
│   └── after/OrderResource.java       (Bob-generated cancel endpoint)
├── 03-add-cancel-mcp-tool/
│   ├── prompt.md
│   └── after/McpToolService.java      (Bob-generated cancelOrder @Tool method)
├── 04-security-hardening/
│   ├── prompt.md
│   └── after/                         (Bob-improved security layer)
└── 05-frontend-refinement/
    ├── prompt.md
    └── after/                         (Bob-improved UI components)
```

## Demo Sequence (Money Shot)

The key Bob interaction to show judges:

1. Open this repository in Bob IDE
2. Use the prompt in `02-add-cancel-endpoint/prompt.md`:
   ```
   Add a POST /orders/{id}/cancel endpoint to OrderResource.java that:
   - Validates the order exists (404 if not)
   - Rejects cancellation of SHIPPED or DELIVERED orders (409 Conflict)
   - Uses optimistic locking (@Version field) to prevent double-cancellation
   - Updates the order status to CANCELLED
   - Includes full OpenAPI annotations (@Operation, @APIResponse)
   - Generates a unit test in OrderResourceTest
   ```
3. Review Bob's output, accept the changes
4. Quarkus hot-reloads enterprise-service automatically
5. Call `POST /mcp/refresh` (or click Refresh in dashboard)
6. Watch the `cancelOrder` tool appear in the Tools panel
7. Chat: "Cancel order 1001"
