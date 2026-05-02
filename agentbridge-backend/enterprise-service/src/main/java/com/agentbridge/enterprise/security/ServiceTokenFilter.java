package com.agentbridge.enterprise.security;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import org.eclipse.microprofile.config.inject.ConfigProperty;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class ServiceTokenFilter implements ContainerRequestFilter {

    @Inject
    @ConfigProperty(name = "agentbridge.service.token")
    String serviceToken;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        
        // Allow public access to OpenAPI and Swagger UI
        if (path.startsWith("q/") || path.equals("q/openapi") || path.equals("q/swagger-ui")) {
            return;
        }
        
        String token = requestContext.getHeaderString("X-Service-Token");
        
        if (token == null || !token.equals(serviceToken)) {
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Invalid service token")
                    .build()
            );
        }
    }
}

// Made with Bob
