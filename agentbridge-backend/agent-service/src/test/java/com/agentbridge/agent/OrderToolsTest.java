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
import java.util.List;
import java.util.Map;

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
        assertThat(captor.getValue().getArguments()).isEmpty();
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
        assertThat(captor.getValue().getArguments().get("id")).isEqualTo(1001L);
    }

    // ── createOrder ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("createOrder passes item, quantity, price, and customer name to mcp-server")
    void createOrderPassesAllParams() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":99}"));

        service.createOrder("Widget Pro", 2, 49.99, "Alice Smith");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var args = captor.getValue().getArguments();
        assertThat(captor.getValue().getToolName()).isEqualTo("createOrder");
        assertThat(args.get("item")).isEqualTo("Widget Pro");
        assertThat(args.get("quantity")).isEqualTo(2);
        assertThat(args.get("price")).isEqualTo(49.99);
        assertThat(args.get("customerName")).isEqualTo("Alice Smith");
    }

    @Test
    @DisplayName("createOrder validates all required parameters")
    void createOrderValidatesRequiredParams() {
        // Test missing item
        String result1 = service.createOrder(null, 5, 1000.0, "Alice");
        assertThat(result1).contains("Error").contains("item");

        // Test empty item
        String result2 = service.createOrder("", 5, 1000.0, "Alice");
        assertThat(result2).contains("Error").contains("item");

        // Test missing customer name
        String result3 = service.createOrder("Laptop", 5, 1000.0, null);
        assertThat(result3).contains("Error").contains("customer name");

        // Test invalid quantity
        String result4 = service.createOrder("Laptop", 0, 1000.0, "Alice");
        assertThat(result4).contains("Error").contains("quantity");

        // Test invalid price
        String result5 = service.createOrder("Laptop", 5, 0.0, "Alice");
        assertThat(result5).contains("Error").contains("price");

        // Verify no MCP calls were made for invalid inputs
        verify(mcpServerClient, never()).callTool(anyString(), any());
    }

    @Test
    @DisplayName("createOrder: 'order 5 laptops for Alice at $1000 each' scenario")
    void createOrderScenario1() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":1001,\"item\":\"Laptop\",\"quantity\":5,\"price\":1000.0,\"customerName\":\"Alice\"}"));

        String result = service.createOrder("Laptop", 5, 1000.0, "Alice");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var args = captor.getValue().getArguments();
        assertThat(args.get("item")).isEqualTo("Laptop");
        assertThat(args.get("quantity")).isEqualTo(5);
        assertThat(args.get("price")).isEqualTo(1000.0);
        assertThat(args.get("customerName")).isEqualTo("Alice");
        assertThat(result).contains("Laptop");
    }

    @Test
    @DisplayName("createOrder: 'buy 3 phones for Bob at $500 per unit' scenario")
    void createOrderScenario2() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":1002,\"item\":\"Phone\",\"quantity\":3,\"price\":500.0,\"customerName\":\"Bob\"}"));

        String result = service.createOrder("Phone", 3, 500.0, "Bob");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var args = captor.getValue().getArguments();
        assertThat(args.get("item")).isEqualTo("Phone");
        assertThat(args.get("quantity")).isEqualTo(3);
        assertThat(args.get("price")).isEqualTo(500.0);
        assertThat(args.get("customerName")).isEqualTo("Bob");
    }

    @Test
    @DisplayName("createOrder: 'I want 10 widgets for Carol, $25 each' scenario")
    void createOrderScenario3() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":1003,\"item\":\"Widget\",\"quantity\":10,\"price\":25.0,\"customerName\":\"Carol\"}"));

        String result = service.createOrder("Widget", 10, 25.0, "Carol");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var args = captor.getValue().getArguments();
        assertThat(args.get("item")).isEqualTo("Widget");
        assertThat(args.get("quantity")).isEqualTo(10);
        assertThat(args.get("price")).isEqualTo(25.0);
        assertThat(args.get("customerName")).isEqualTo("Carol");
    }

    @Test
    @DisplayName("createOrder trims whitespace from item and customer name")
    void createOrderTrimsWhitespace() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(successResponse("{\"id\":1004}"));

        service.createOrder("  Laptop  ", 2, 999.99, "  Alice Smith  ");

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());

        var args = captor.getValue().getArguments();
        assertThat(args.get("item")).isEqualTo("Laptop");
        assertThat(args.get("customerName")).isEqualTo("Alice Smith");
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
        assertThat(captor.getValue().getArguments().get("id")).isEqualTo(1001L);
        assertThat(result).contains("CANCELLED");
    }

    // ── error handling ────────────────────────────────────────────────────────

    @Test
    @DisplayName("returns error message string when mcp-server reports failure")
    void returnsErrorMessageOnFailure() {
        when(mcpServerClient.callTool(anyString(), any()))
                .thenReturn(failureResponse("Order not found"));

        String result = service.cancelOrder(9999L);

        assertThat(result).contains("Tool call failed");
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
        ToolCallResponse response = new ToolCallResponse();
        response.setError(false);
        response.setContent(List.of(Map.of("type", "text", "text", result)));
        return response;
    }

    private static ToolCallResponse failureResponse(String error) {
        ToolCallResponse response = new ToolCallResponse();
        response.setError(true);
        response.setContent(List.of(Map.of("type", "text", "text", error)));
        return response;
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
