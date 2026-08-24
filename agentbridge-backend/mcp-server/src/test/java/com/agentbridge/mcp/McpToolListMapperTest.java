package com.agentbridge.mcp.dto;

import com.agentbridge.scanner.model.EndpointMapping;
import com.agentbridge.scanner.model.InputSchema;
import com.agentbridge.scanner.model.SchemaProperty;
import com.agentbridge.scanner.model.ToolDefinition;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class McpToolListMapperTest {

    @Test
    void flattensNestedToolDefinition() {
        SchemaProperty id = new SchemaProperty();
        id.setType("integer");
        id.setLocation("PATH");
        id.setDescription("Order id");

        Map<String, SchemaProperty> properties = new LinkedHashMap<>();
        properties.put("id", id);

        InputSchema schema = new InputSchema();
        schema.setType("object");
        schema.setProperties(properties);
        schema.setRequired(List.of("id"));

        EndpointMapping mapping = new EndpointMapping();
        mapping.setMethod("DELETE");
        mapping.setPath("/orders/{id}");
        mapping.setServiceUrl("http://localhost:8090");

        ToolDefinition tool = new ToolDefinition();
        tool.setName("cancelOrder");
        tool.setDescription("Cancel an order");
        tool.setInputSchema(schema);
        tool.setEndpointMapping(mapping);

        McpToolListItem item = McpToolListMapper.toListItem(tool);
        assertEquals("cancelOrder", item.getName());
        assertEquals("DELETE", item.getHttpMethod());
        assertEquals("/orders/{id}", item.getPath());
        assertEquals(1, item.getParameters().size());
        assertEquals("id", item.getParameters().get(0).getName());
        assertEquals("PATH", item.getParameters().get(0).getLocation());
        assertTrue(item.getParameters().get(0).isRequired());
    }
}
