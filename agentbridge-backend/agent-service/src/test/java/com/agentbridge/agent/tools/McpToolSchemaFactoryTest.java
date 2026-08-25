package com.agentbridge.agent.tools;

import com.agentbridge.agent.model.McpListedParameter;
import com.agentbridge.agent.model.McpListedTool;
import dev.langchain4j.agent.tool.ToolSpecification;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolSchemaFactoryTest {

    @Test
    void includesMethodPathAndRequiredIntegerParam() {
        McpListedTool tool = new McpListedTool();
        tool.setName("getOrder");
        tool.setDescription("Get order by ID");
        tool.setHttpMethod("GET");
        tool.setPath("/orders/{id}");

        McpListedParameter id = new McpListedParameter();
        id.setName("id");
        id.setType("integer");
        id.setRequired(true);
        id.setLocation("PATH");
        id.setDescription("Order id");
        tool.setParameters(List.of(id));

        ToolSpecification spec = McpToolSchemaFactory.toSpecification(tool);

        assertThat(spec.name()).isEqualTo("getOrder");
        assertThat(spec.description()).contains("Get order by ID").contains("GET /orders/{id}");
        assertThat(spec.parameters().properties()).containsKey("id");
        assertThat(spec.parameters().required()).containsExactly("id");
    }

    @Test
    void noParamsStillBuildsObjectSchema() {
        McpListedTool tool = new McpListedTool();
        tool.setName("listOrders");
        tool.setDescription("List all orders");
        tool.setHttpMethod("GET");
        tool.setPath("/orders");

        ToolSpecification spec = McpToolSchemaFactory.toSpecification(tool);

        assertThat(spec.parameters().properties()).isNullOrEmpty();
        assertThat(spec.parameters().required()).isNullOrEmpty();
    }
}
