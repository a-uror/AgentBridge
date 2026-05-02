package com.agentbridge.agent;

import com.agentbridge.agent.model.ToolCallRequest;
import com.agentbridge.agent.model.ToolCallResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link McpToolService} — verifies that each {@code @Tool} method
 * builds the correct {@link ToolCallRequest} and calls the mcp-server REST client.
 *
 * <p>Uses Mockito to avoid a live mcp-server connection.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("McpToolService — @Tool method contracts")
class OrderToolsTest {

    @Mock
    private McpServerClient mcpServerClient;

    private McpToolService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new McpToolService();
        inject(service, "mcpServerClient", mcpServerClient);
    }

    // ── listOrders ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("listOrders calls mcp-server with toolName=listOrders and empty params")
    void listOrdersCallsMcpServer() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("[{\"id\":1}]"));

        String result = service.listOrders();

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        assertThat(captor.getValue().getToolName()).isEqualTo("listOrders");
        assertThat(captor.getValue().getParameters()).isEmpty();
        assertThat(result).contains("[{\"id\":1}]");
    }

    // ── getOrder ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getOrder passes the correct order ID to the mcp-server")
    void getOrderPassesCorrectId() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":1001}"));

        service.getOrder(1001L);

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        assertThat(captor.getValue().getToolName()).isEqualTo("getOrder");
        assertThat(captor.getValue().getParameters().get("id")).isEqualTo(1001L);
    }

    // ── createOrder ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("createOrder passes product, quantity, price, and customer info to mcp-server")
    void createOrderPassesAllParams() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":99}"));

        service.createOrder("Widget Pro", 2, 49.99, "Alice Smith", "alice@example.com");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var params = captor.getValue().getParameters();
        assertThat(captor.getValue().getToolName()).isEqualTo("createOrder");
        assertThat(params.get("product")).isEqualTo("Widget Pro");
        assertThat(params.get("quantity")).isEqualTo(2);
        assertThat(params.get("price")).isEqualTo(49.99);
        assertThat(params.get("customerName")).isEqualTo("Alice Smith");
        assertThat(params.get("customerEmail")).isEqualTo("alice@example.com");
    }

    @Test
    @DisplayName("createOrder handles null customer name and email gracefully")
    void createOrderHandlesNullCustomerFields() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":100}"));

        assertThat(service.createOrder("Gadget", 1, 9.99, null, null))
                .doesNotContain("null");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());
        assertThat(captor.getValue().getParameters().get("customerName")).isEqualTo("");
        assertThat(captor.getValue().getParameters().get("customerEmail")).isEqualTo("");
    }

    // ── cancelOrder ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("cancelOrder passes the correct order ID with toolName=cancelOrder")
    void cancelOrderPassesCorrectId() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"status\":\"CANCELLED\"}"));

        String result = service.cancelOrder(1001L);

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        assertThat(captor.getValue().getToolName()).isEqualTo("cancelOrder");
        assertThat(captor.getValue().getParameters().get("id")).isEqualTo(1001L);
        assertThat(result).contains("CANCELLED");
    }

    // ── error handling ────────────────────────────────────────────────────────

    @Test
    @DisplayName("returns error message string when mcp-server reports failure")
    void returnsErrorMessageOnFailure() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(failureResponse("Order not found"));

        String result = service.cancelOrder(9999L);

        assertThat(result).contains("Error");
        assertThat(result).contains("Order not found");
    }

    @Test
    @DisplayName("generates a unique X-Request-ID (UUID) for each tool call")
    void generatesUniqueRequestIds() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("[]"));

        service.listOrders();
        service.listOrders();

        ArgumentCaptor<String> requestIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(mcpServerClient, times(2)).callTool(requestIdCaptor.capture(), any());

        var ids = requestIdCaptor.getAllValues();
        assertThat(ids.get(0)).isNotEqualTo(ids.get(1));
        // Both should look like UUIDs
        assertThat(ids.get(0)).matches("[0-9a-f-]{36}");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static ToolCallResponse successResponse(String result) {
        return ToolCallResponse.success("listOrders", result, 10L, "test-id");
    }

    private static ToolCallResponse failureResponse(String error) {
        return ToolCallResponse.failure("cancelOrder", error, 0L, "test-id");
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field f = clazz.getDeclaredField(fieldName);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        throw new NoSuchFieldException("Field '" + fieldName + "' not found in " + target.getClass());
    }
}
