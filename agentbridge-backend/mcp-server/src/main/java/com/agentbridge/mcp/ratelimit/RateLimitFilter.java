package com.agentbridge.mcp.ratelimit;

import io.github.bucket4j.Bucket;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

@Provider
@Priority(2000)
@ApplicationScoped
public class RateLimitFilter implements ContainerRequestFilter {

    @Inject
    RateLimitStore rateLimitStore;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String authHeader = requestContext.getHeaderString("Authorization");
        String callerKey = (authHeader != null) ? authHeader : "anonymous";

        Bucket bucket = rateLimitStore.getBucket(callerKey);

        if (!bucket.tryConsume(1)) {
            requestContext.abortWith(
                Response.status(429)
                    .entity("Rate limit exceeded")
                    .build()
            );
        }
    }
}
