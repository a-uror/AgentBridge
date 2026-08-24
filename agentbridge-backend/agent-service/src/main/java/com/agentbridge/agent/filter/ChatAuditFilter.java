package com.agentbridge.agent.filter;

import com.agentbridge.agent.model.ChatRequest;
import com.agentbridge.agent.model.ChatResponse;
import com.agentbridge.agent.util.PiiRedactor;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * JAX-RS filter that audits all POST /api/chat requests and responses.
 *
 * <p>Records structured audit logs in the format:
 * <pre>
 * [AUDIT] sessionId={} message={} status={} durationMs={} toolsUsed={}
 * </pre>
 *
 * <p>This filter captures:
 * <ul>
 *   <li>Session ID (from request body or defaults to "default-session")</li>
 *   <li>User message (first 200 characters)</li>
 *   <li>Request timestamp</li>
 *   <li>HTTP response status</li>
 *   <li>Processing duration in milliseconds</li>
 *   <li>Whether MCP tools were invoked (derived from response)</li>
 * </ul>
 *
 * <p>The structured log format enables easy parsing by log aggregators like
 * Splunk, ELK, or CloudWatch for analytics and monitoring.
 *
 * <p>Priority: 1000 (runs after authentication/authorization filters)
 */
@Provider
@Priority(1000)
public class ChatAuditFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger log = LoggerFactory.getLogger(ChatAuditFilter.class);

    @Inject
    public PiiRedactor piiRedactor;  // Public for testing

    /** Property key for storing request start time in the request context. */
    private static final String START_TIME_PROPERTY = "audit.startTime";

    /** Property key for storing session ID in the request context. */
    private static final String SESSION_ID_PROPERTY = "audit.sessionId";

    /** Property key for storing truncated message in the request context. */
    private static final String MESSAGE_PROPERTY = "audit.message";

    /** Maximum characters to log from the user message. */
    private static final int MAX_MESSAGE_LENGTH = 200;

    // ──────────────────────────────────────────────────────────────────────────
    // ContainerRequestFilter - Capture request details
    // ──────────────────────────────────────────────────────────────────────────

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        // Only audit POST /api/chat requests
        if (!shouldAudit(requestContext)) {
            return;
        }

        // Record start time for duration calculation
        requestContext.setProperty(START_TIME_PROPERTY, System.currentTimeMillis());

        // Extract and cache request details
        try {
            ChatRequest chatRequest = extractChatRequest(requestContext);
            if (chatRequest != null) {
                String sessionId = chatRequest.getSessionId() != null
                        ? chatRequest.getSessionId()
                        : "default-session";
                String message = truncateMessage(chatRequest.getMessage());

                requestContext.setProperty(SESSION_ID_PROPERTY, sessionId);
                requestContext.setProperty(MESSAGE_PROPERTY, message);
            }
        } catch (Exception e) {
            log.warn("Failed to extract chat request for audit: {}", e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ContainerResponseFilter - Log audit entry
    // ──────────────────────────────────────────────────────────────────────────

    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) throws IOException {
        // Only audit POST /api/chat requests
        if (!shouldAudit(requestContext)) {
            return;
        }

        // Calculate processing duration
        Long startTime = (Long) requestContext.getProperty(START_TIME_PROPERTY);
        long durationMs = startTime != null
                ? System.currentTimeMillis() - startTime
                : -1;

        // Retrieve cached request details
        String sessionId = (String) requestContext.getProperty(SESSION_ID_PROPERTY);
        String message = (String) requestContext.getProperty(MESSAGE_PROPERTY);

        // Redact PII from message before logging
        String redactedMessage = piiRedactor.redact(message != null ? message : "unknown");

        // Extract response details
        int status = responseContext.getStatus();
        boolean toolsUsed = detectToolUsage(responseContext);

        // Log structured audit entry with PII-redacted message
        log.info("[AUDIT] sessionId={} message=\"{}\" status={} durationMs={} toolsUsed={}",
                sessionId != null ? sessionId : "unknown",
                redactedMessage,
                status,
                durationMs,
                toolsUsed);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helper methods
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Determines if the request should be audited.
     * Matches POST chat regardless of leading slash / application-path quirks
     * ({@code /api/chat}, {@code api/chat}, {@code chat}).
     */
    public boolean shouldAudit(ContainerRequestContext requestContext) {
        String method = requestContext.getMethod();
        if (!"POST".equalsIgnoreCase(method)) {
            return false;
        }
        String path = requestContext.getUriInfo().getPath();
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized = path.startsWith("/") ? path.substring(1) : path;
        // Drop trailing slash
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return "api/chat".equals(normalized)
                || "chat".equals(normalized)
                || normalized.endsWith("/api/chat")
                || normalized.endsWith("/chat");
    }

    /**
     * Extracts the ChatRequest from the request body.
     * Preserves the input stream for downstream processing.
     */
    private ChatRequest extractChatRequest(ContainerRequestContext requestContext) throws IOException {
        InputStream originalStream = requestContext.getEntityStream();
        if (originalStream == null) {
            return null;
        }

        // Read the stream into a byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len;
        while ((len = originalStream.read(buffer)) > -1) {
            baos.write(buffer, 0, len);
        }
        baos.flush();

        byte[] requestBody = baos.toByteArray();

        // Reset the stream for downstream consumers
        requestContext.setEntityStream(new ByteArrayInputStream(requestBody));

        // Parse JSON manually (simple approach for ChatRequest)
        String json = new String(requestBody, StandardCharsets.UTF_8);
        return parseChatRequest(json);
    }

    /**
     * Simple JSON parser for ChatRequest.
     * Extracts "message" and "sessionId" fields.
     */
    private ChatRequest parseChatRequest(String json) {
        ChatRequest request = new ChatRequest();

        // Extract message field
        String messagePattern = "\"message\"\\s*:\\s*\"([^\"]+)\"";
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(messagePattern);
        java.util.regex.Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            request.setMessage(matcher.group(1));
        }

        // Extract sessionId field (optional)
        String sessionIdPattern = "\"sessionId\"\\s*:\\s*\"([^\"]+)\"";
        pattern = java.util.regex.Pattern.compile(sessionIdPattern);
        matcher = pattern.matcher(json);
        if (matcher.find()) {
            request.setSessionId(matcher.group(1));
        }

        return request;
    }

    /**
     * Truncates the message to MAX_MESSAGE_LENGTH characters.
     * Adds "..." suffix if truncated.
     */
    private String truncateMessage(String message) {
        if (message == null) {
            return "";
        }
        if (message.length() <= MAX_MESSAGE_LENGTH) {
            return message;
        }
        return message.substring(0, MAX_MESSAGE_LENGTH) + "...";
    }

    /**
     * Detects if MCP tools were used by examining the response entity.
     * Looks for the toolCallsMade field in ChatResponse or tool-related keywords.
     */
    private boolean detectToolUsage(ContainerResponseContext responseContext) {
        Object entity = responseContext.getEntity();

        // Check if entity is a ChatResponse with tool calls
        if (entity instanceof ChatResponse) {
            ChatResponse chatResponse = (ChatResponse) entity;
            return chatResponse.getToolCallsMade() != null
                    && !chatResponse.getToolCallsMade().isEmpty();
        }

        // Fallback: check if response body contains tool-related keywords
        // (for cases where entity is not yet serialized)
        if (entity instanceof String) {
            String responseBody = (String) entity;
            return responseBody.contains("toolCallsMade")
                    || responseBody.contains("🔧")  // Tool badge emoji
                    || responseBody.contains("Tool:");
        }

        return false;
    }
}

