package com.agentbridge.agent;

import com.agentbridge.agent.filter.ChatAuditFilter;
import com.agentbridge.agent.model.ChatRequest;
import com.agentbridge.agent.model.ChatResponse;
import com.agentbridge.agent.util.PiiRedactor;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the ChatAuditFilter.
 *
 * <p>These are pure unit tests that don't require Quarkus to start.
 * They verify the filter logic using mocks.
 *
 * <p>For integration tests that verify actual HTTP requests, see the
 * AGENT_SERVICE_TEST_PLAN.md document.
 */
class ChatAuditFilterTest {

    private ChatAuditFilter filter;

    @Mock
    private ContainerRequestContext requestContext;

    @Mock
    private ContainerResponseContext responseContext;

    @Mock
    private UriInfo uriInfo;

    @Mock
    private PiiRedactor piiRedactor;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        filter = new ChatAuditFilter();
        filter.piiRedactor = piiRedactor;
        
        // Default behavior: pass through without redaction for most tests
        when(piiRedactor.redact(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    /**
     * Test that POST /api/chat requests are processed by the filter.
     */
    @Test
    void testChatRequestIsProcessed() throws IOException {
        // Setup
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");

        String requestBody = """
            {
                "message": "Hello, test message",
                "sessionId": "test-session-001"
            }
            """;
        ByteArrayInputStream inputStream = new ByteArrayInputStream(
            requestBody.getBytes(StandardCharsets.UTF_8)
        );
        when(requestContext.getEntityStream()).thenReturn(inputStream);

        // Execute
        filter.filter(requestContext);

        // Verify
        verify(requestContext).setProperty(eq("audit.startTime"), any(Long.class));
        verify(requestContext).setProperty("audit.sessionId", "test-session-001");
        verify(requestContext).setProperty("audit.message", "Hello, test message");
    }

    /**
     * Test that GET /api/health is NOT processed by the filter.
     */
    @Test
    void testHealthEndpointNotProcessed() throws IOException {
        // Setup
        when(requestContext.getMethod()).thenReturn("GET");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/health");

        // Execute
        filter.filter(requestContext);

        // Verify - no properties should be set
        verify(requestContext, never()).setProperty(anyString(), any());
    }

    @Test
    void shouldAuditMatchesSlashlessQuarkusPath() {
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("api/chat");
        assertTrue(filter.shouldAudit(requestContext));
    }

    @Test
    void shouldAuditMatchesChatOnlyPath() {
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("chat");
        assertTrue(filter.shouldAudit(requestContext));
    }

    @Test
    void shouldAuditRejectsGetChat() {
        when(requestContext.getMethod()).thenReturn("GET");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        assertFalse(filter.shouldAudit(requestContext));
    }

    /**
     * Test that long messages are truncated to 200 characters.
     */
    @Test
    void testLongMessageTruncation() throws IOException {
        // Setup
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");

        String longMessage = "A".repeat(300);
        String requestBody = String.format("""
            {
                "message": "%s",
                "sessionId": "test-truncation"
            }
            """, longMessage);
        ByteArrayInputStream inputStream = new ByteArrayInputStream(
            requestBody.getBytes(StandardCharsets.UTF_8)
        );
        when(requestContext.getEntityStream()).thenReturn(inputStream);

        // Execute
        filter.filter(requestContext);

        // Verify - message should be truncated to 200 chars + "..."
        verify(requestContext).setProperty(eq("audit.message"), argThat(msg ->
            msg instanceof String && ((String) msg).length() == 203 && ((String) msg).endsWith("...")
        ));
    }

    /**
     * Test that requests without sessionId use default session.
     */
    @Test
    void testDefaultSessionId() throws IOException {
        // Setup
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");

        String requestBody = """
            {
                "message": "Test without session ID"
            }
            """;
        ByteArrayInputStream inputStream = new ByteArrayInputStream(
            requestBody.getBytes(StandardCharsets.UTF_8)
        );
        when(requestContext.getEntityStream()).thenReturn(inputStream);

        // Execute
        filter.filter(requestContext);

        // Verify - should use default-session
        verify(requestContext).setProperty("audit.sessionId", "default-session");
    }

    /**
     * Test that tool usage is detected from ChatResponse.
     */
    @Test
    void testToolUsageDetection() throws IOException {
        // Setup request context
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        when(requestContext.getProperty("audit.startTime")).thenReturn(System.currentTimeMillis());
        when(requestContext.getProperty("audit.sessionId")).thenReturn("test-session");
        when(requestContext.getProperty("audit.message")).thenReturn("Test message");

        // Setup response context with tool calls
        ChatResponse response = ChatResponse.of("Test reply", 100);
        response.setToolCallsMade(List.of("listOrders", "getOrder"));
        when(responseContext.getEntity()).thenReturn(response);
        when(responseContext.getStatus()).thenReturn(200);

        // Execute
        filter.filter(requestContext, responseContext);

        // Verify - the filter should log with toolsUsed=true
        // (actual log verification would require a log capture mechanism)
    }

    /**
     * Test that PII is redacted from email addresses in messages.
     */
    @Test
    void testEmailRedaction() throws IOException {
        // Setup request context
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        when(requestContext.getProperty("audit.startTime")).thenReturn(System.currentTimeMillis());
        when(requestContext.getProperty("audit.sessionId")).thenReturn("test-session");
        when(requestContext.getProperty("audit.message")).thenReturn("Contact alice@example.com for details");

        // Setup PiiRedactor to actually redact
        when(piiRedactor.redact("Contact alice@example.com for details"))
            .thenReturn("Contact a***@example.com for details");

        // Setup response context
        when(responseContext.getEntity()).thenReturn(ChatResponse.of("Reply", 50));
        when(responseContext.getStatus()).thenReturn(200);

        // Execute
        filter.filter(requestContext, responseContext);

        // Verify PiiRedactor was called with the message
        verify(piiRedactor).redact("Contact alice@example.com for details");
    }

    /**
     * Test that PII is redacted from phone numbers in messages.
     */
    @Test
    void testPhoneRedaction() throws IOException {
        // Setup request context
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        when(requestContext.getProperty("audit.startTime")).thenReturn(System.currentTimeMillis());
        when(requestContext.getProperty("audit.sessionId")).thenReturn("test-session");
        when(requestContext.getProperty("audit.message")).thenReturn("Call me at +1-555-0101");

        // Setup PiiRedactor to actually redact
        when(piiRedactor.redact("Call me at +1-555-0101"))
            .thenReturn("Call me at ***-***-****");

        // Setup response context
        when(responseContext.getEntity()).thenReturn(ChatResponse.of("Reply", 50));
        when(responseContext.getStatus()).thenReturn(200);

        // Execute
        filter.filter(requestContext, responseContext);

        // Verify PiiRedactor was called with the message
        verify(piiRedactor).redact("Call me at +1-555-0101");
    }

    /**
     * Test that PII is redacted from credit card numbers in messages.
     */
    @Test
    void testCreditCardRedaction() throws IOException {
        // Setup request context
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        when(requestContext.getProperty("audit.startTime")).thenReturn(System.currentTimeMillis());
        when(requestContext.getProperty("audit.sessionId")).thenReturn("test-session");
        when(requestContext.getProperty("audit.message")).thenReturn("Card number is 1234-5678-9012-3456");

        // Setup PiiRedactor to actually redact
        when(piiRedactor.redact("Card number is 1234-5678-9012-3456"))
            .thenReturn("Card number is ****-****-****-****");

        // Setup response context
        when(responseContext.getEntity()).thenReturn(ChatResponse.of("Reply", 50));
        when(responseContext.getStatus()).thenReturn(200);

        // Execute
        filter.filter(requestContext, responseContext);

        // Verify PiiRedactor was called with the message
        verify(piiRedactor).redact("Card number is 1234-5678-9012-3456");
    }

    /**
     * Test that PiiRedactor handles null messages gracefully.
     */
    @Test
    void testNullMessageRedaction() throws IOException {
        // Setup request context
        when(requestContext.getMethod()).thenReturn("POST");
        when(requestContext.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("/api/chat");
        when(requestContext.getProperty("audit.startTime")).thenReturn(System.currentTimeMillis());
        when(requestContext.getProperty("audit.sessionId")).thenReturn("test-session");
        when(requestContext.getProperty("audit.message")).thenReturn(null);

        // Setup PiiRedactor to handle null
        when(piiRedactor.redact("unknown")).thenReturn("");

        // Setup response context
        when(responseContext.getEntity()).thenReturn(ChatResponse.of("Reply", 50));
        when(responseContext.getStatus()).thenReturn(200);

        // Execute
        filter.filter(requestContext, responseContext);

        // Verify PiiRedactor was called with "unknown" (the default for null messages)
        verify(piiRedactor).redact("unknown");
    }
}

