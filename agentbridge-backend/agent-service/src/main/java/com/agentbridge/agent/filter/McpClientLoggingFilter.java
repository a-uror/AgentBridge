package com.agentbridge.agent.filter;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.client.ClientResponseContext;
import jakarta.ws.rs.client.ClientResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * JAX-RS client filter that logs all HTTP requests and responses for the MCP REST client.
 * 
 * <p>This filter is automatically registered for all REST clients in the application.
 * It logs:
 * <ul>
 *   <li>Request: method, URI, headers</li>
 *   <li>Response: status code, headers, body preview</li>
 * </ul>
 * 
 * <p>CRITICAL for debugging: If this filter shows no logs, it means the REST client
 * is not being invoked at all (likely LangChain4j is hallucinating responses).
 */
@Provider
public class McpClientLoggingFilter implements ClientRequestFilter, ClientResponseFilter {

    private static final Logger log = LoggerFactory.getLogger(McpClientLoggingFilter.class);

    @Override
    public void filter(ClientRequestContext requestContext) throws IOException {
        log.info("╔════════════════════════════════════════════════════════════════");
        log.info("║ MCP REST CLIENT REQUEST");
        log.info("╠════════════════════════════════════════════════════════════════");
        log.info("║ Method: {}", requestContext.getMethod());
        log.info("║ URI: {}", requestContext.getUri());
        log.info("║ Headers:");
        requestContext.getHeaders().forEach((key, values) -> {
            values.forEach(value -> {
                // Redact Authorization header for security
                if ("Authorization".equalsIgnoreCase(key)) {
                    log.info("║   {}: Bearer ***REDACTED***", key);
                } else {
                    log.info("║   {}: {}", key, value);
                }
            });
        });
        
        if (requestContext.hasEntity()) {
            log.info("║ Has Entity: true");
            log.info("║ Entity Class: {}", requestContext.getEntity().getClass().getName());
        } else {
            log.info("║ Has Entity: false");
        }
        
        log.info("╚════════════════════════════════════════════════════════════════");
    }

    @Override
    public void filter(ClientRequestContext requestContext, ClientResponseContext responseContext) throws IOException {
        log.info("╔════════════════════════════════════════════════════════════════");
        log.info("║ MCP REST CLIENT RESPONSE");
        log.info("╠════════════════════════════════════════════════════════════════");
        log.info("║ Status: {} {}", responseContext.getStatus(), responseContext.getStatusInfo().getReasonPhrase());
        log.info("║ Headers:");
        responseContext.getHeaders().forEach((key, values) -> {
            values.forEach(value -> log.info("║   {}: {}", key, value));
        });
        
        if (responseContext.hasEntity()) {
            // Read and log response body (then restore it for the client)
            InputStream originalStream = responseContext.getEntityStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            
            byte[] buffer = new byte[1024];
            int len;
            while ((len = originalStream.read(buffer)) > -1) {
                baos.write(buffer, 0, len);
            }
            baos.flush();
            
            byte[] responseBytes = baos.toByteArray();
            String responseBody = new String(responseBytes, StandardCharsets.UTF_8);
            
            // Log preview (first 500 chars)
            String preview = responseBody.length() > 500 
                ? responseBody.substring(0, 500) + "... (truncated)" 
                : responseBody;
            log.info("║ Body Preview: {}", preview);
            log.info("║ Body Length: {} bytes", responseBytes.length);
            
            // Restore the stream for the client to read
            responseContext.setEntityStream(new BufferedInputStream(
                new java.io.ByteArrayInputStream(responseBytes)
            ));
        } else {
            log.info("║ Has Entity: false");
        }
        
        log.info("╚════════════════════════════════════════════════════════════════");
    }
}

// Made with Bob
