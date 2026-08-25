package com.agentbridge.agent.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Response body for {@code POST /api/chat}.
 *
 * <p>Contains the agent's natural-language reply, the list of MCP tool calls
 * that were made to produce it, and timing metadata for the dashboard.
 *
 * <p>JSON example:
 * <pre>{@code
 * {
 *   "reply": "You have 5 orders. Here's a summary:\n- Order 1001: Enterprise Widget Pro (NEW)\n...",
 *   "toolCallsMade": ["listOrders"],
 *   "processingTimeMs": 1234,
 *   "timestamp": "2024-01-16T08:00:01.234Z",
 *   "error": false
 * }
 * }</pre>
 */
public class ChatResponse {

    /** The agent's natural-language reply to the user's message. */
    private String reply;

    /**
     * Names of MCP tools that were invoked to generate this reply.
     * Empty for conversational messages that didn't require tool calls.
     * Displayed in the dashboard to show which tools were used.
     */
    private List<String> toolCallsMade = new ArrayList<>();

    /** Wall-clock time from request receipt to response generation (milliseconds). */
    private long processingTimeMs;

    /** UTC timestamp when the response was generated. */
    private Instant timestamp;

    /** True when this body accompanies a non-2xx chat failure (still structured for the UI). */
    private boolean error;

    // ──────────────────────────────────────────────────────────────────────────
    // Factory methods
    // ──────────────────────────────────────────────────────────────────────────

    public static ChatResponse of(String reply, long processingTimeMs) {
        return of(reply, processingTimeMs, List.of());
    }

    public static ChatResponse of(String reply, long processingTimeMs, List<String> toolCallsMade) {
        ChatResponse r = new ChatResponse();
        r.reply = reply;
        r.processingTimeMs = processingTimeMs;
        r.timestamp = Instant.now();
        r.error = false;
        if (toolCallsMade != null && !toolCallsMade.isEmpty()) {
            r.toolCallsMade = new ArrayList<>(toolCallsMade);
        }
        return r;
    }

    public static ChatResponse error(String reply, long processingTimeMs, List<String> toolCallsMade) {
        ChatResponse r = of(reply, processingTimeMs, toolCallsMade);
        r.error = true;
        return r;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Getters / Setters
    // ──────────────────────────────────────────────────────────────────────────

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }

    public List<String> getToolCallsMade() { return toolCallsMade; }
    public void setToolCallsMade(List<String> toolCallsMade) { this.toolCallsMade = toolCallsMade; }

    public long getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(long processingTimeMs) { this.processingTimeMs = processingTimeMs; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public boolean isError() { return error; }
    public void setError(boolean error) { this.error = error; }
}
