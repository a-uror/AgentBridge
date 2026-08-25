package com.agentbridge.mcp.idempotency;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.concurrent.TimeUnit;

/**
 * Idempotency for requests that carry {@code X-Request-ID}.
 *
 * <ul>
 *   <li>First attempt is allowed through; the key is marked in-progress only.</li>
 *   <li>On a successful (2xx) response, status + entity are cached.</li>
 *   <li>On failure, the in-progress marker is cleared so a legitimate retry can proceed.</li>
 *   <li>A later retry with the same ID replays the cached success body and status.</li>
 * </ul>
 */
@Provider
@Priority(3000)
@ApplicationScoped
public class IdempotencyFilter implements ContainerRequestFilter, ContainerResponseFilter {

    static final String PROPERTY_REQUEST_ID = "agentbridge.idempotency.request-id";
    static final String PROPERTY_CLAIMED = "agentbridge.idempotency.claimed";

    @Inject
    @ConfigProperty(name = "agentbridge.idempotency.ttl-minutes", defaultValue = "5")
    int ttlMinutes;

    private Cache<String, IdempotencyEntry> cache;

    @PostConstruct
    public void init() {
        cache = Caffeine.newBuilder()
            .expireAfterWrite(Math.max(1, ttlMinutes), TimeUnit.MINUTES)
            .maximumSize(10000)
            .build();
    }

    /** Package-visible for unit tests without CDI. */
    void initForTest(int ttlMinutes) {
        this.ttlMinutes = ttlMinutes;
        init();
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String requestId = requestContext.getHeaderString("X-Request-ID");
        if (requestId == null || requestId.isBlank()) {
            return;
        }

        IdempotencyEntry existing = cache.getIfPresent(requestId);
        if (existing != null) {
            if (existing.isComplete()) {
                requestContext.abortWith(existing.toResponse());
                return;
            }
            // Another request with this ID is still in flight.
            requestContext.abortWith(
                Response.status(Response.Status.CONFLICT)
                    .entity("Request in progress: " + requestId)
                    .type(MediaType.TEXT_PLAIN)
                    .build()
            );
            return;
        }

        // Claim the key as in-progress so concurrent duplicates get 409.
        // Do not store a success body until the response filter sees 2xx.
        cache.put(requestId, IdempotencyEntry.inProgress());
        requestContext.setProperty(PROPERTY_REQUEST_ID, requestId);
        requestContext.setProperty(PROPERTY_CLAIMED, Boolean.TRUE);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Object claimed = requestContext.getProperty(PROPERTY_CLAIMED);
        if (!Boolean.TRUE.equals(claimed)) {
            return;
        }

        String requestId = (String) requestContext.getProperty(PROPERTY_REQUEST_ID);
        if (requestId == null || requestId.isBlank()) {
            return;
        }

        int status = responseContext.getStatus();
        if (status >= 200 && status < 300) {
            MediaType mediaType = responseContext.getMediaType();
            Object entity = responseContext.getEntity();
            cache.put(requestId, IdempotencyEntry.completed(status, mediaType, entity));
        } else {
            // Validation / upstream failure: drop the claim so a retry can succeed.
            cache.invalidate(requestId);
        }
    }

    /** Snapshot used by tests. */
    IdempotencyEntry peek(String requestId) {
        return cache.getIfPresent(requestId);
    }
}
