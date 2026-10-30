package com.agentbridge.agent.tools;

import com.agentbridge.agent.model.McpListedTool;
import com.agentbridge.agent.model.McpToolsListPayload;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpDynamicToolProviderTest {

    @Mock
    private McpToolCatalog catalog;

    @Mock
    private McpDynamicToolExecutor mcpExecutor;

    @Mock
    private McpRefreshToolExecutor refreshExecutor;

    private McpDynamicToolProvider provider;

    @BeforeEach
    void setUp() throws Exception {
        provider = new McpDynamicToolProvider();
        inject(provider, "catalog", catalog);
        inject(provider, "mcpExecutor", mcpExecutor);
        inject(provider, "refreshExecutor", refreshExecutor);
    }

    @Test
    void exposesRegistryToolsPlusRefresh() {
        McpListedTool listOrders = new McpListedTool();
        listOrders.setName("listOrders");
        listOrders.setDescription("List all orders");
        listOrders.setHttpMethod("GET");
        listOrders.setPath("/orders");

        McpListedTool byStatus = new McpListedTool();
        byStatus.setName("listOrdersByStatus");
        byStatus.setDescription("List orders by status");
        byStatus.setHttpMethod("GET");
        byStatus.setPath("/orders/status/{status}");

        when(catalog.list()).thenReturn(List.of(listOrders, byStatus));

        ToolProviderResult result = provider.provideTools(
                new ToolProviderRequest("sid", dev.langchain4j.data.message.UserMessage.from("list orders")));

        assertThat(result.tools().keySet())
                .extracting(ToolSpecification::name)
                .containsExactlyInAnyOrder("listOrders", "listOrdersByStatus", "refreshToolRegistry");
        assertThat(result.tools().get(result.tools().keySet().stream()
                .filter(spec -> "listOrdersByStatus".equals(spec.name()))
                .findFirst()
                .orElseThrow())).isSameAs(mcpExecutor);
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
