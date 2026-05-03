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
        // Register this sink with the audit store for real-time updates
        auditStore.registerSink(eventSink, sse);
        
        // Send initial snapshot
        try {
            List<AuditEntry> entries = auditStore.getAll();
            for (AuditEntry entry : entries) {
                eventSink.send(sse.newEventBuilder()
                    .name("audit")
                    .data(entry)
                    .mediaType(MediaType.APPLICATION_JSON_TYPE)
                    .build());
            }
        } catch (Exception e) {
            // Log error but keep connection open
            System.err.println("Error sending initial audit snapshot: " + e.getMessage());
        }
        // Connection stays open - will be closed when client disconnects
    }
}

// Made with Bob
