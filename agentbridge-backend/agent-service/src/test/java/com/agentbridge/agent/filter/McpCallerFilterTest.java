package com.agentbridge.agent.filter;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class McpCallerFilterTest {

    @Test
    void setsAgentWhenHeaderMissing() throws Exception {
        ClientRequestContext ctx = mock(ClientRequestContext.class);
        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        when(ctx.getHeaders()).thenReturn(headers);

        new McpCallerFilter().filter(ctx);

        assertThat(headers.getFirst(McpCallerFilter.HEADER)).isEqualTo(McpCallerFilter.AGENT);
    }

    @Test
    void doesNotOverrideExistingCaller() throws Exception {
        ClientRequestContext ctx = mock(ClientRequestContext.class);
        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        headers.putSingle(McpCallerFilter.HEADER, "form");
        when(ctx.getHeaders()).thenReturn(headers);

        new McpCallerFilter().filter(ctx);

        assertThat(headers.getFirst(McpCallerFilter.HEADER)).isEqualTo("form");
    }
}
