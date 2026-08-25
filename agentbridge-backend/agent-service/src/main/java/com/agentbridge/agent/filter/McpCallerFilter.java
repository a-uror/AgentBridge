package com.agentbridge.agent.filter;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;

/**
 * Marks every agent-service → mcp-server call as coming from the agent
 * so audit badges can distinguish chat from dashboard forms.
 */
@Provider
public class McpCallerFilter implements ClientRequestFilter {

    static final String HEADER = "X-Caller";
    static final String AGENT = "agent";

    @Override
    public void filter(ClientRequestContext requestContext) throws IOException {
        if (!requestContext.getHeaders().containsKey(HEADER)) {
            requestContext.getHeaders().putSingle(HEADER, AGENT);
        }
    }
}
