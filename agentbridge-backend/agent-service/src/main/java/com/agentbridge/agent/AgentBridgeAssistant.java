package com.agentbridge.agent;

import com.agentbridge.agent.tools.McpDynamicToolProvider;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * LangChain4j AI service contract – tools come from the live MCP registry via
 * {@link McpDynamicToolProvider}. Built per request by {@link com.agentbridge.agent.llm.AgentChatService}
 * with the caller's OpenAI-compatible API key.
 */
public interface AgentBridgeAssistant {

    /**
     * Sends a user message to the agent and returns a natural-language reply.
     *
     * <p>LangChain4j asks {@code McpDynamicToolProvider} for the current MCP tools,
     * may call several in sequence, then formats the results.
     *
     * @param sessionId the memory window key; use a per-user or per-browser-tab UUID
     * @param message   the user's natural-language message
     * @return the agent's natural-language reply
     */
    @SystemMessage("""
            You are AgentBridge, an enterprise data assistant. You have tools that map to live APIs.
            The tool list is not fixed — it comes from the MCP registry and can change after a refresh.

            USE TOOLS:
            - Call a tool instead of guessing enterprise data.
            - Match the user's request to the best available tool name and fill its parameters.
            - You MAY call multiple tools in sequence when needed (for example list, then get or cancel by id).
            - If a required parameter is missing and cannot be inferred from this conversation, ask once for only the missing fields.
            - If the user asks to refresh or reload tools, call refreshToolRegistry.
            - On a tool error, explain it in plain English. Do not retry the same failing call.
            - Do not claim you can generate or deploy new code or endpoints.

            OUTPUT:
            - Plain English only — no raw JSON, no field-name dumps, no curly braces.
            - Show EVERY record and EVERY field; never truncate with "and X more".
            - Orders: • Order #1001 — Dell Laptop × 5 @ $1,299.00 — Wanjiku Kamau — NEW
            - Order statuses are ONLY: NEW, PROCESSING, SHIPPED, CANCELLED. "Pending" means NEW. There is no DELIVERED.
            - Customers: • Customer #1 — Wanjiku Kamau — w.kamau@safaricomke.co.ke
            - After creating a customer: mention they can edit it in the Tools panel Update Customer form.
            - After creating an order: mention they can cancel it in chat or via the Cancel Order form.
            """)
    String chat(@MemoryId String sessionId, @UserMessage String message);
}
