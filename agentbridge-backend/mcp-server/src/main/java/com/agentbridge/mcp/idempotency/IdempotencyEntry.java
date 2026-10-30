package com.agentbridge.mcp.idempotency;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Cache value for an idempotency key: either in-flight or a completed success.
 */
final class IdempotencyEntry {

    private final boolean complete;
    private final int status;
    private final MediaType mediaType;
    private final Object entity;

    private IdempotencyEntry(boolean complete, int status, MediaType mediaType, Object entity) {
        this.complete = complete;
        this.status = status;
        this.mediaType = mediaType;
        this.entity = entity;
    }

    static IdempotencyEntry inProgress() {
        return new IdempotencyEntry(false, 0, null, null);
    }

    static IdempotencyEntry completed(int status, MediaType mediaType, Object entity) {
        return new IdempotencyEntry(true, status, mediaType, entity);
    }

    boolean isComplete() {
        return complete;
    }

    Response toResponse() {
        Response.ResponseBuilder builder = Response.status(status);
        if (mediaType != null) {
            builder.type(mediaType);
        }
        if (entity != null) {
            builder.entity(entity);
        }
        return builder.build();
    }
}
