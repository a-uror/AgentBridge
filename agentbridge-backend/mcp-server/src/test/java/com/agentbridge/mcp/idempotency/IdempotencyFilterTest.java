package com.agentbridge.mcp.idempotency;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotencyFilterTest {

    private IdempotencyFilter filter;
    private final Map<String, Object> properties = new HashMap<>();

    @BeforeEach
    void setUp() {
        filter = new IdempotencyFilter();
        filter.initForTest(5);
        properties.clear();
    }

    @Test
    void blankRequestIdIsIgnored() {
        ContainerRequestContext req = mockRequest(null);
        filter.filter(req);
        verify(req, never()).abortWith(any());
    }

    @Test
    void firstRequestClaimsKeyWithoutAborting() {
        ContainerRequestContext req = mockRequest("req-1");
        filter.filter(req);
        verify(req, never()).abortWith(any());
        assertNotNull(filter.peek("req-1"));
        assertTrue(Boolean.TRUE.equals(properties.get(IdempotencyFilter.PROPERTY_CLAIMED)));
    }

    @Test
    void successfulResponseIsCachedAndReplayed() {
        ContainerRequestContext req1 = mockRequest("req-2");
        filter.filter(req1);

        ContainerResponseContext res = mock(ContainerResponseContext.class);
        when(res.getStatus()).thenReturn(200);
        when(res.getMediaType()).thenReturn(MediaType.APPLICATION_JSON_TYPE);
        when(res.getEntity()).thenReturn("{\"ok\":true}");
        filter.filter(req1, res);

        ArgumentCaptor<Response> captor = ArgumentCaptor.forClass(Response.class);
        ContainerRequestContext req2 = mockRequest("req-2");
        filter.filter(req2);
        verify(req2).abortWith(captor.capture());

        Response replay = captor.getValue();
        assertEquals(200, replay.getStatus());
        assertEquals("{\"ok\":true}", replay.getEntity());
    }

    @Test
    void failedResponseDoesNotPoisonCache() {
        ContainerRequestContext req1 = mockRequest("req-3");
        filter.filter(req1);

        ContainerResponseContext res = mock(ContainerResponseContext.class);
        when(res.getStatus()).thenReturn(400);
        when(res.getEntity()).thenReturn("bad request");
        filter.filter(req1, res);

        assertNull(filter.peek("req-3"));

        ContainerRequestContext req2 = mockRequest("req-3");
        filter.filter(req2);
        verify(req2, never()).abortWith(any());
    }

    @Test
    void concurrentInProgressReturnsConflict() {
        ContainerRequestContext req1 = mockRequest("req-4");
        filter.filter(req1);

        ArgumentCaptor<Response> captor = ArgumentCaptor.forClass(Response.class);
        ContainerRequestContext req2 = mockRequest("req-4");
        // Simulate a second concurrent caller that has its own property map
        Map<String, Object> otherProps = new HashMap<>();
        when(req2.getHeaderString("X-Request-ID")).thenReturn("req-4");
        when(req2.getProperty(any())).thenAnswer(inv -> otherProps.get(inv.getArgument(0)));
        org.mockito.Mockito.doAnswer(inv -> {
            otherProps.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(req2).setProperty(any(), any());

        filter.filter(req2);
        verify(req2).abortWith(captor.capture());
        assertEquals(409, captor.getValue().getStatus());
    }

    private ContainerRequestContext mockRequest(String requestId) {
        ContainerRequestContext req = mock(ContainerRequestContext.class);
        when(req.getHeaderString("X-Request-ID")).thenReturn(requestId);
        when(req.getProperty(any())).thenAnswer(inv -> properties.get(inv.getArgument(0)));
        org.mockito.Mockito.doAnswer(inv -> {
            properties.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(req).setProperty(any(), any());

        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getRequestUri()).thenReturn(URI.create("http://localhost/mcp/tools/call"));
        when(req.getUriInfo()).thenReturn(uriInfo);
        return req;
    }
}
