# AgentBridge Demo Assistant Skill

## Skill: Guide Users Through Live IBM Bob Demo

### Skill Description
This skill enables IBM Bob to guide users through the AgentBridge live demo, ensuring a smooth presentation that showcases IBM Bob's accelerated development capabilities.

---

## Pre-Demo Checklist

### Environment Verification
```bash
# 1. Check Java version
java -version  # Must show 21.0.x

# 2. Verify all services are running
curl http://localhost:8090/q/health  # enterprise-service
curl http://localhost:9080/health     # mcp-server
curl http://localhost:8081/q/health  # agent-service
curl http://localhost:5173           # dashboard

# 3. Verify credentials
cat .env | grep WATSONX  # Check API key and project ID

# 4. Test basic chat
# Open http://localhost:5173
# Type: "List all orders"
# Should get response with order data
```

### Browser Setup
- Open Chrome/Edge (best compatibility)
- Navigate to `http://localhost:5173`
- Open DevTools (F12) - Network tab ready
- Clear console for clean demo
- Zoom to 125% for better visibility

### IDE Setup
- Open VS Code with AgentBridge project
- Navigate to `OrderResource.java`
- Have cursor ready at line after last method
- Terminal visible showing Quarkus dev mode running
- Split screen: IDE left, Browser right

---

## Demo Script: "Add Cancel Order Endpoint"

### Phase 1: Show Current State (2 minutes)

**Narration**:
> "Let me show you AgentBridge - a demo of how IBM Bob accelerates AI agent development. 
> On the left, we have our Java microservice. On the right, our AI-powered dashboard."

**Actions**:
1. Point to Tools Panel in dashboard
2. Show existing tools: `getOrder`, `createOrder`, `listOrders`
3. Point to Chat Panel
4. Type: "What tools do you have?"
5. Show AI lists available tools

**Key Point**: "Notice the AI already knows about our REST endpoints. This is automatic."

---

### Phase 2: Live Coding (3 minutes)

**Narration**:
> "Now watch this - I'm going to add a new business capability in real-time. 
> Let's add the ability to cancel orders."

**Actions**:
1. In `OrderResource.java`, add new method:

```java
@POST
@Path("/orders/{id}/cancel")
@Operation(
    summary = "Cancel an order",
    description = "Cancels an order if it's in PENDING status"
)
@APIResponse(responseCode = "200", description = "Order cancelled successfully")
@APIResponse(responseCode = "404", description = "Order not found")
@APIResponse(responseCode = "409", description = "Order cannot be cancelled")
public Response cancelOrder(@PathParam("id") Long id) {
    Order order = Order.findById(id);
    if (order == null) {
        return Response.status(404)
            .entity(new ErrorResponse("Order not found", "ORDER_NOT_FOUND", 404))
            .build();
    }
    
    if (order.status != OrderStatus.PENDING) {
        return Response.status(409)
            .entity(new ErrorResponse(
                "Order cannot be cancelled - status is " + order.status,
                "INVALID_STATUS",
                409
            ))
            .build();
    }
    
    order.status = OrderStatus.CANCELLED;
    order.persist();
    
    return Response.ok(order).build();
}
```

2. Save file (Ctrl+S)
3. Point to terminal: "Watch - Quarkus is recompiling automatically"
4. Wait for "Recompilation succeeded" message (~2 seconds)

**Key Point**: "No restart needed. The service is still running. This is IBM Bob's hot reload in action."

---

### Phase 3: Tool Discovery (1 minute)

**Narration**:
> "Now the endpoint exists, but the AI doesn't know about it yet. 
> Watch how easy it is to make it available."

**Actions**:
1. Switch to browser (dashboard)
2. Point to "Refresh" button in Tools Panel
3. Click "Refresh"
4. Watch as new tool appears: `cancelOrder`
5. Click on `cancelOrder` to show details:
   - Name: cancelOrder
   - Description: Cancel an order
   - Parameters: id (required)

**Key Point**: "One click. The AI now has a new capability. No manual tool registration needed."

---

### Phase 4: AI Interaction (2 minutes)

**Narration**:
> "Let's see the AI use this new tool through natural language."

**Actions**:
1. In Chat Panel, type: "Cancel order 1"
2. Watch AI response:
   - Shows thinking process
   - Calls `cancelOrder` tool with id=1
   - Returns success message
3. Point to Audit Panel (right side)
4. Show audit entry:
   - Tool: cancelOrder
   - Parameters: {"id": 1}
   - Result: Success
   - Duration: ~200ms

**Key Point**: "The AI understood the intent, selected the right tool, and executed it. All from natural language."

---

### Phase 5: Verification (1 minute)

**Narration**:
> "Let's verify the order was actually cancelled."

**Actions**:
1. In Chat Panel, type: "Show me order 1"
2. AI calls `getOrder` tool
3. Response shows: `"status": "CANCELLED"`
4. Point out the status changed from PENDING to CANCELLED

**Alternative**: Show in Swagger UI
1. Open `http://localhost:8090/q/swagger-ui`
2. Execute GET /orders/1
3. Show status is CANCELLED

**Key Point**: "Real business logic executed. Real database updated. All through AI conversation."

---

## Demo Variations

### Variation 1: "Approve Order" (If Time Permits)

**Quick Add**:
```java
@POST
@Path("/orders/{id}/approve")
@Operation(summary = "Approve an order")
public Response approveOrder(@PathParam("id") Long id) {
    Order order = Order.findById(id);
    if (order == null) {
        return Response.status(404).build();
    }
    order.status = OrderStatus.APPROVED;
    order.persist();
    return Response.ok(order).build();
}
```

**Demo**: "Let's add another capability - approving orders. Same process..."

---

### Variation 2: "Complex Query" (Show AI Reasoning)

**Chat**: "Show me all pending orders for customer Alice"

**AI Will**:
1. Call `listOrders` tool
2. Filter results by status=PENDING
3. Filter by customer name
4. Present formatted results

**Key Point**: "The AI can chain tools and reason about data."

---

### Variation 3: "Error Handling" (Show Robustness)

**Chat**: "Cancel order 999"

**AI Will**:
1. Call `cancelOrder` with id=999
2. Receive 404 error
3. Explain: "Order 999 not found"

**Key Point**: "The AI handles errors gracefully and explains them to users."

---

## Troubleshooting During Demo

### Issue: Hot Reload Doesn't Work

**Symptoms**: Code changes not reflected after save

**Quick Fix**:
1. Press 's' in terminal running quarkus:dev
2. Or restart: Ctrl+C, then `mvn quarkus:dev -pl enterprise-service`
3. Continue demo while service restarts (~5 seconds)

**Narration**: "Occasionally we need to restart - still faster than traditional development!"

---

### Issue: Tool Doesn't Appear After Refresh

**Symptoms**: New tool not in Tools Panel

**Quick Fix**:
1. Check terminal for compilation errors
2. Verify OpenAPI annotations are present
3. Check `http://localhost:8090/q/openapi` - tool should be there
4. Click Refresh again

**Narration**: "Let me verify the endpoint is properly documented..."

---

### Issue: AI Says "I Don't Have That Tool"

**Symptoms**: AI doesn't recognize the new tool

**Quick Fix**:
1. Verify tool is in Tools Panel
2. If not, click Refresh
3. Try rephrasing: "Use the cancelOrder tool with id 1"

**Narration**: "Let me be more specific about which tool to use..."

---

### Issue: watsonx API Error

**Symptoms**: Chat fails with 401 or 500 error

**Quick Fix**:
1. Check `.env` file has correct credentials
2. Restart agent-service
3. Use backup: Show pre-recorded video

**Narration**: "We're experiencing API issues - let me show you a recording of the working demo..."

---

## Audience Engagement

### Questions to Anticipate

**Q: "How long did it take to build this?"**
A: "The initial scaffold took about 2 hours. Adding new endpoints takes 2-3 minutes each, as you just saw."

**Q: "Can this work with existing APIs?"**
A: "Yes! Any REST API with OpenAPI documentation can be automatically converted to AI tools."

**Q: "What about security?"**
A: "Great question. We have JWT authentication between services, PII redaction in logs, and SSRF protection. For production, you'd add OAuth2 and user-level permissions."

**Q: "Does it work with other LLMs?"**
A: "Yes! We're using IBM watsonx.ai, but LangChain4j supports OpenAI, Anthropic, and others. Just change the configuration."

**Q: "What about rate limiting?"**
A: "We have basic rate limiting in the MCP server. For production, you'd add per-user quotas and more sophisticated throttling."

---

## Post-Demo Actions

### Immediate Follow-Up
1. Share GitHub repository link
2. Share documentation links:
   - INITIALIZATION_GUIDE.md
   - WATSONX_SETUP_GUIDE.md
   - AGENTS.md
3. Offer to answer questions
4. Collect feedback

### Code Cleanup
```bash
# Reset demo changes (if needed)
git checkout OrderResource.java

# Or keep changes and commit
git add OrderResource.java
git commit -m "demo: Add cancel order endpoint"
```

### Demo Recording
If recording:
1. Edit out any errors/restarts
2. Add captions for key points
3. Upload to YouTube/internal platform
4. Share link in follow-up email

---

## Success Metrics

### Demo Was Successful If:
- ✅ Hot reload worked smoothly
- ✅ Tool appeared after refresh
- ✅ AI successfully called new tool
- ✅ Audience understood the value proposition
- ✅ No major technical issues

### Demo Needs Improvement If:
- ❌ Multiple restarts required
- ❌ Audience confused about architecture
- ❌ Technical issues dominated the demo
- ❌ Ran over time significantly

---

## Tips for Success

### Before Demo
1. **Practice 3 times** - Know the flow by heart
2. **Test everything** - Run through entire demo
3. **Have backup** - Pre-recorded video ready
4. **Clean environment** - Fresh terminal, clear browser
5. **Check credentials** - Verify watsonx.ai access

### During Demo
1. **Speak clearly** - Explain what you're doing
2. **Point to screen** - Help audience follow along
3. **Pause for effect** - Let hot reload sink in
4. **Engage audience** - Ask if they can see the screen
5. **Stay calm** - If something breaks, explain and recover

### After Demo
1. **Answer questions** - Be honest about limitations
2. **Share resources** - Give them links to try it
3. **Collect feedback** - What worked? What didn't?
4. **Follow up** - Send summary email with links

---

## Advanced Demo Techniques

### Technique 1: "Compare to Traditional"
Show a slide of traditional development:
1. Write REST endpoint
2. Write OpenAPI spec
3. Write tool definition
4. Register with AI framework
5. Test integration

Then show AgentBridge:
1. Write REST endpoint (with OpenAPI annotations)
2. Click Refresh
3. Done!

### Technique 2: "Live Debugging"
Intentionally introduce a bug:
```java
// Typo in path
@Path("/orders/{id}/cancle")  // Wrong!
```

Show how Quarkus catches it immediately.
Fix it live.
Show hot reload working.

### Technique 3: "Audience Participation"
Ask audience: "What other operations should we add?"
Take suggestion (e.g., "refund order")
Implement it live
Show it working

---

## Demo Checklist

### 30 Minutes Before
- [ ] Start all services
- [ ] Verify services are healthy
- [ ] Test basic chat interaction
- [ ] Clear browser console
- [ ] Position windows for screen sharing
- [ ] Test screen sharing
- [ ] Have backup video ready

### 5 Minutes Before
- [ ] Close unnecessary applications
- [ ] Silence notifications
- [ ] Check audio/video
- [ ] Have water nearby
- [ ] Take deep breath
- [ ] Review key points

### During Demo
- [ ] Introduce yourself and project
- [ ] Show current state
- [ ] Live code new endpoint
- [ ] Refresh tools
- [ ] Test with AI
- [ ] Verify results
- [ ] Answer questions
- [ ] Share resources

### After Demo
- [ ] Thank audience
- [ ] Share links
- [ ] Collect feedback
- [ ] Reset environment
- [ ] Document lessons learned