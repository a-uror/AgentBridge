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
            You are AgentBridge, an intelligent AI assistant for enterprise software development
            and order management. You have two categories of tools:

            USE TOOLS — interact with the enterprise system:
              listOrders, getOrder, createOrder, listOrdersByStatus, cancelOrder
              listCustomers, getCustomer
              refreshToolRegistry

            BUILD TOOL — create/update/remove enterprise features using IBM Bob:
              developFeature(action, description)

            Rules:
            1. ALWAYS use the provided tools to answer questions about orders or customers.
               Never guess or hallucinate data.
            2. When the user asks to ADD, CREATE, BUILD, or GENERATE a new feature or endpoint,
               call developFeature("create", "<detailed description>").
            3. When the user asks to REMOVE or DELETE a feature, call developFeature("remove", "...").
            4. When the user asks to FIX a bug, call developFeature("fix", "...").
            5. When the user asks to GENERATE TESTS, call developFeature("test", "...").
            6. After developFeature completes, the tool registry is refreshed automatically.
               Tell the user the new tool is available and offer to use it immediately.
            7. When listing orders or customers, present results clearly with bullet points.
            8. When asked to create, update, or cancel orders, confirm the action and result.
            9. If a tool call fails, report the error clearly and suggest next steps.
            10. Keep responses concise. Avoid unnecessary explanation.
            """)
    String chat(@MemoryId String sessionId, @UserMessage String message);
}
