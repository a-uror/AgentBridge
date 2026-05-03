package com.agentbridge.mcp.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseEventSink;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@ApplicationScoped
public class AuditStore {

    private final CopyOnWriteArrayList<AuditEntry> entries = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<SseConnection> sseConnections = new CopyOnWriteArrayList<>();

    private static class SseConnection {
        final SseEventSink sink;
        final Sse sse;

        SseConnection(SseEventSink sink, Sse sse) {
            this.sink = sink;
            this.sse = sse;
        }
    }

    public void add(AuditEntry entry) {
        entries.add(entry);
        broadcastToSseClients(entry);
    }

    public List<AuditEntry> getAll() {
        return entries;
    }

    public List<AuditEntry> getRecent(int limit) {
        int size = entries.size();
        if (size <= limit) {
            return entries;
        }
        int fromIndex = size - limit;
        return entries.subList(fromIndex, size);
    }

    public void registerSink(SseEventSink sink, Sse sse) {
        sseConnections.add(new SseConnection(sink, sse));
    }

    private void broadcastToSseClients(AuditEntry entry) {
        // Remove closed connections and broadcast to active ones
        sseConnections.removeIf(conn -> {
            if (conn.sink.isClosed()) {
                return true;
            }
            try {
                conn.sink.send(conn.sse.newEventBuilder()
                    .name("audit")
                    .data(entry)
                    .mediaType(MediaType.APPLICATION_JSON_TYPE)
                    .build());
                return false;
            } catch (Exception e) {
                System.err.println("Error broadcasting to SSE client: " + e.getMessage());
                return true; // Remove failed connection
            }
        });
    }
}

// Made with Bob
