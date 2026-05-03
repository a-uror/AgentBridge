package com.agentbridge.agent.model;

import java.util.List;
import java.util.Map;

/**
 * Response body returned by POST /mcp/tools/call.
 * Matches McpToolCallResponse on the mcp-server:
 *   {"content":[{"type":"text","text":"..."}], "error": false}
 */
public class ToolCallResponse {

    // MCP server returns a content array: [{type:"text", text:"<payload>"}]
    private List<Map<String, Object>> content;

    // Jackson maps isError() getter → "error" JSON field
    private boolean error;

    public List<Map<String, Object>> getContent() { return content; }
    public void setContent(List<Map<String, Object>> content) { this.content = content; }

    public boolean isError() { return error; }
    public void setError(boolean error) { this.error = error; }

    /** Convenience: true when the call succeeded (no error). */
    public boolean isSuccess() { return !error; }

    /** Extracts the plain-text payload from content[0].text, or returns fallback. */
    public String getText() {
        if (content != null && !content.isEmpty()) {
            Object text = content.get(0).get("text");
            if (text != null) return text.toString();
        }
        return null;
    }
}

// Made with Bob
