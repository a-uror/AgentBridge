package com.agentbridge.agent.tools;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.model.McpListedTool;
import com.agentbridge.agent.model.McpToolsListPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpToolCatalogTest {

    @Mock
    private McpServerClient mcpServerClient;

    private McpToolCatalog catalog;

    @BeforeEach
    void setUp() throws Exception {
        catalog = new McpToolCatalog();
        inject(catalog, "mcpServerClient", mcpServerClient);
    }

    @Test
    void reusesSnapshotWhenLastRefreshedUnchanged() {
        when(mcpServerClient.listTools()).thenReturn(payload("t1", tool("listOrders")));

        List<McpListedTool> first = catalog.list();
        List<McpListedTool> second = catalog.list();

        assertThat(first).hasSize(1);
        assertThat(second).isSameAs(first);
        verify(mcpServerClient, times(2)).listTools();
    }

    @Test
    void reloadAfterInvalidate() {
        when(mcpServerClient.listTools())
                .thenReturn(payload("t1", tool("listOrders")))
                .thenReturn(payload("t2", tool("listOrders"), tool("listOrdersByStatus")));

        assertThat(catalog.list()).hasSize(1);
        catalog.invalidate();
        assertThat(catalog.list()).extracting(McpListedTool::getName)
                .containsExactly("listOrders", "listOrdersByStatus");
    }

    @Test
    void refreshRegistryInvalidatesThenReloads() {
        when(mcpServerClient.refresh()).thenReturn(Map.of("added", 1, "totalTools", 2));
        when(mcpServerClient.listTools()).thenReturn(payload("t2", tool("listOrdersByStatus")));

        Map<String, Object> result = catalog.refreshRegistry();

        assertThat(result.get("added")).isEqualTo(1);
        assertThat(catalog.list()).extracting(McpListedTool::getName).containsExactly("listOrdersByStatus");
        verify(mcpServerClient).refresh();
    }

    private static McpToolsListPayload payload(String lastRefreshed, McpListedTool... tools) {
        McpToolsListPayload payload = new McpToolsListPayload();
        payload.setLastRefreshed(lastRefreshed);
        payload.setTools(List.of(tools));
        payload.setCount(tools.length);
        return payload;
    }

    private static McpListedTool tool(String name) {
        McpListedTool tool = new McpListedTool();
        tool.setName(name);
        return tool;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
