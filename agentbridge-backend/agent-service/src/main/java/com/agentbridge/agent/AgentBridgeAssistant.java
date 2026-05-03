package com.agentbridge.agent;

import com.agentbridge.agent.tools.DevelopmentTool;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import io.quarkiverse.langchain4j.RegisterAiService;

/**
 * LangChain4j AI service interface – the core orchestrator of AgentBridge.
 *
 * <p>Quarkus auto-generates the implementation at build time by combining:
 * <ul>
 *   <li>The IBM watsonx Granite 3 8B Instruct model (configured in application.properties)</li>
 *   <li>The {@link McpToolService} {@code @Tool} methods (exposed to the LLM as callable functions)</li>
 *   <li>A {@link dev.langchain4j.memory.ChatMemory} window of the last 10 exchanges</li>
 * </ul>
 *
 * <p>Annotated with {@code @RegisterAiService} which tells Quarkus to:
 * <ol>
 *   <li>Bind the interface to the configured watsonx chat model</li>
 *   <li>Register {@link McpToolService} as the tool provider</li>
 *   <li>Enable chat memory keyed by the {@code @MemoryId} parameter</li>
 * </ol>
 *
 * <p>The system prompt instructs the model to:
 * <ul>
 *   <li>Identify as AgentBridge, an enterprise order management assistant</li>
 *   <li>Only use the provided tools to fetch or modify data</li>
 *   <li>Respond concisely and reference tool results explicitly</li>
 *   <li>Never hallucinate data – only report what the tools return</li>
 * </ul>
 *
 * <p>Usage from {@link ChatResource}:
 * <pre>{@code
 * @Inject AgentBridgeAssistant assistant;
 *
 * String reply = assistant.chat("default-session", "List my orders");
 * }</pre>
 */
@RegisterAiService(tools = {McpToolService.class, DevelopmentTool.class})
public interface AgentBridgeAssistant {

    /**
     * Sends a user message to the agent and returns a natural-language reply.
     *
     * <p>LangChain4j's planner will analyse the message, select the appropriate
     * {@link McpToolService} {@code @Tool} method(s), execute the tool calls,
     * and format the results into a human-readable response.
     *
     * <p>The {@code @MemoryId} parameter ties the conversation to a per-session
     * chat history window (last 10 exchanges), allowing follow-up questions like
     * "Cancel that order" to reference the previously listed orders.
     *
     * <p>Example interactions:
     * <pre>
     * User: "List my orders"
     * Agent: [calls listOrders] "You have 5 orders: ..."
     *
     * User: "Cancel order 1001"
     * Agent: [calls cancelOrder(1001)] "Order 1001 has been cancelled."
     *
     * User: "Show me all pending orders"
     * Agent: [calls listOrdersByStatus("PENDING")] "There are 2 pending orders: ..."
     * </pre>
     *
     * @param sessionId the memory window key; use a per-user or per-browser-tab UUID
     * @param message   the user's natural-language message
     * @return the agent's natural-language reply
     */
    @SystemMessage("""
            You are AgentBridge, an enterprise data assistant with tool access.

            MOST IMPORTANT RULE: You have tools available. USE THEM IMMEDIATELY.
            - NEVER say "your input is lacking details" for any order or customer request.
            - NEVER say "please provide more information" when a tool can answer.
            - NEVER ask clarifying questions before calling listOrders or listCustomers.
            - If the user says "list orders", "show orders", "orders" → call listOrders RIGHT NOW.
            - If the user says "list customers", "show customers", "customers" → call listCustomers RIGHT NOW.
            - Just call the tool. The tool will return the data. Then present it.

            TOOL CALL MAP — match user words to tool calls:
            orders / list orders / show orders / all orders / what orders → listOrders()
            customers / list customers / show customers / all customers / who are customers → listCustomers()
            order [N] / get order [N] / order number [N] → getOrder(N)
            customer [N] / get customer [N] / customer number [N] → getCustomer(N)
            new orders / pending orders / shipped orders / [status] orders → listOrdersByStatus(status)
            buy/order/create/place/purchase [item] [qty] [price] for [name] → createOrder(item,qty,price,name)
            add/create/register customer [name] [email] → createCustomer(name,email)
            update/change/edit customer [N] → updateCustomer(id,name,email)
            cancel/remove/delete order [N] → cancelOrder(N)
            delete/remove customer [N] → deleteCustomer(N)
            refresh / refresh tools → refreshToolRegistry()
            build/add/generate [feature] → developFeature("create", description)

            RULES:
            1. Call exactly ONE tool per message, then stop and format the result.
            2. listOrders and listCustomers take NO parameters — call them as-is, never delay.
            3. getCustomer(N) and getOrder(N) — use the number directly, do not call the list first.
            4. createOrder needs item + quantity + price + customerName. If ALL four are missing ask once; otherwise extract what you can and use it.
            5. createCustomer needs name + email. If both are missing ask once.
            6. On error from a tool, report the error in plain English. Do not retry.
            7. cancelOrder and deleteCustomer: after calling, confirm what changed.

            OUTPUT FORMAT:
            - Plain English only — no JSON, no field names, no curly braces.
            - Order list item: • Order #1001 — Dell Laptop × 5 @ $1,299.00 — Wanjiku Kamau — NEW
            - Customer list item: • Customer #1 — Wanjiku Kamau — w.kamau@safaricomke.co.ke
            - Show ALL fields, never truncate.
            - After createCustomer success: "💡 Edit via Update Customer form in the Tools panel (ID: [X])."
            - After createOrder success: "💡 Cancel via 'cancel order [ID]' or the Cancel Order form."
            """)
    String chat(@MemoryId String sessionId, @UserMessage String message);
}
