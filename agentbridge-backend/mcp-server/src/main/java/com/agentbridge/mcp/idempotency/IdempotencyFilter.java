package com.agentbridge.mcp.idempotency;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.util.concurrent.TimeUnit;

@Provider
@Priority(3000)
@ApplicationScoped
public class IdempotencyFilter implements ContainerRequestFilter {

    private Cache<String, String> seenRequests;

    @PostConstruct
    public void init() {
        seenRequests = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(10000)
            .build();
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String requestId = requestContext.getHeaderString("X-Request-ID");
        
        if (requestId == null || requestId.isBlank()) {
            return;
        }

        String seen = seenRequests.getIfPresent(requestId);
        if (seen != null) {
            requestContext.abortWith(
                Response.status(Response.Status.OK)
                    .entity("Duplicate request: " + requestId)
                    .build()
            );
            return;
        }

        seenRequests.put(requestId, "seen");
    }
}

// Made with Bob
