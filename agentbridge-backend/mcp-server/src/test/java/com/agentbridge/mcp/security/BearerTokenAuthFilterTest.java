package com.agentbridge.mcp.security;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BearerTokenAuthFilterTest {

    private BearerTokenAuthFilter filter;

    @BeforeEach
    void setUp() throws Exception {
        filter = new BearerTokenAuthFilter();
        Field field = BearerTokenAuthFilter.class.getDeclaredField("serviceToken");
        field.setAccessible(true);
        field.set(filter, "dev-service-token");
    }

    @Test
    void allowsMatchingBearerToken() {
        ContainerRequestContext ctx = mockContext("/mcp/tools/list", "Bearer dev-service-token");
        filter.filter(ctx);
        verify(ctx, never()).abortWith(any());
    }

    @Test
    void rejectsWrongToken() {
        ContainerRequestContext ctx = mockContext("/mcp/tools/list", "Bearer asdf");
        filter.filter(ctx);
        ArgumentCaptor<jakarta.ws.rs.core.Response> captor =
            ArgumentCaptor.forClass(jakarta.ws.rs.core.Response.class);
        verify(ctx).abortWith(captor.capture());
        assertEquals(401, captor.getValue().getStatus());
    }

    @Test
    void rejectsMissingHeader() {
        ContainerRequestContext ctx = mockContext("mcp/tools/call", null);
        filter.filter(ctx);
        verify(ctx).abortWith(any());
    }

    @Test
    void skipsAuditPaths() {
        ContainerRequestContext ctx = mockContext("mcp/audit/stream", null);
        filter.filter(ctx);
        verify(ctx, never()).abortWith(any());
    }

    private static ContainerRequestContext mockContext(String path, String auth) {
        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getPath()).thenReturn(path);
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(ctx.getHeaderString("Authorization")).thenReturn(auth);
        return ctx;
    }
}
