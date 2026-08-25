package com.agentbridge.agent.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for {@code POST /api/chat}.
 *
 * <p>The dashboard sends this to the agent-service with the user's natural-language
 * message. The agent-service passes it to {@link com.agentbridge.agent.AgentBridgeAssistant}
 * which plans the required MCP tool calls and returns a structured reply.
 *
 * <p>JSON example:
 * <pre>{@code
 * POST /api/chat
 * Content-Type: application/json
 *
 * {
 *   "message": "List my orders",
 *   "sessionId": "user-session-abc123"
 * }
 * }</pre>
 */
public class ChatRequest {

    /**
     * The user's natural-language message.
     * Examples:
     * <ul>
     *   <li>"List my orders"</li>
     *   <li>"Create an order for 3 Enterprise Widget Pros"</li>
     *   <li>"Cancel order 1001"</li>
     *   <li>"Show me all new orders" (status NEW; "pending" also maps to NEW)</li>
     * </ul>
     */
    @NotBlank(message = "Message must not be blank")
    @Size(max = 2000, message = "Message must not exceed 2000 characters")
    private String message;

    /**
     * Optional client-supplied session identifier.
     * Used to associate the conversation with a specific memory window in the agent.
     * If not supplied, the agent-service uses a default shared session.
     */
    private String sessionId;

    // ──────────────────────────────────────────────────────────────────────────
    // Constructors
    // ──────────────────────────────────────────────────────────────────────────

    public ChatRequest() {}

    public ChatRequest(String message) {
        this.message = message;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Getters / Setters
    // ──────────────────────────────────────────────────────────────────────────

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
}
