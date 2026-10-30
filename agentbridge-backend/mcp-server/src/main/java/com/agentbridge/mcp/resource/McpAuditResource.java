package com.agentbridge.mcp.resource;

import com.agentbridge.mcp.audit.AuditEntry;
import com.agentbridge.mcp.audit.AuditStore;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseEventSink;

import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import java.util.List;

@Path("/mcp")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class McpAuditResource {

    @Inject
    AuditStore auditStore;

    @GET
    @Path("/audit")
    public List<AuditEntry> getAudit() {
        return auditStore.getAll();
    }

    @GET
    @Path("/audit/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public void streamAudit(@Context SseEventSink eventSink, @Context Sse sse) {
        // Live events only. History is GET /mcp/audit — replaying the snapshot here
        // duplicates entries on every EventSource reconnect.
        auditStore.registerSink(eventSink, sse);
    }
}

