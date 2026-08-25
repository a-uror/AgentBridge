package com.agentbridge.scanner;

import com.agentbridge.scanner.model.SchemaProperty;
import com.agentbridge.scanner.model.ToolDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ToolDefinitionGeneratorTest {

    private final ToolDefinitionGenerator generator = new ToolDefinitionGenerator();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void extractsPathParamAndRequestBody() throws Exception {
        String spec = """
                {
                  "paths": {
                    "/orders/{id}": {
                      "delete": {
                        "operationId": "cancelOrder",
                        "summary": "Cancel an order",
                        "parameters": [
                          {
                            "name": "id",
                            "in": "path",
                            "required": true,
                            "schema": { "type": "integer" },
                            "description": "Order id"
                          }
                        ]
                      }
                    },
                    "/orders": {
                      "post": {
                        "operationId": "createOrder",
                        "summary": "Create a new order",
                        "requestBody": {
                          "content": {
                            "application/json": {
                              "schema": { "$ref": "#/components/schemas/CreateOrderRequest" }
                            }
                          }
                        }
                      }
                    },
                    "/q/openapi": {
                      "get": { "operationId": "openapiJson" }
                    }
                  },
                  "components": {
                    "schemas": {
                      "CreateOrderRequest": {
                        "type": "object",
                        "required": ["customerName", "item"],
                        "properties": {
                          "customerName": { "type": "string" },
                          "item": { "type": "string" },
                          "quantity": { "type": "integer" },
                          "price": { "type": "number" }
                        }
                      }
                    }
                  }
                }
                """;

        List<ToolDefinition> tools = generator.generateTools(mapper.readTree(spec), "http://localhost:8090");
        assertEquals(2, tools.size());

        ToolDefinition cancel = byName(tools, "cancelOrder");
        assertEquals("DELETE", cancel.getEndpointMapping().getMethod());
        assertEquals("/orders/{id}", cancel.getEndpointMapping().getPath());
        Map<String, SchemaProperty> cancelProps = cancel.getInputSchema().getProperties();
        assertTrue(cancelProps.containsKey("id"));
        assertEquals("PATH", cancelProps.get("id").getLocation());
        assertEquals("integer", cancelProps.get("id").getType());
        assertTrue(cancel.getInputSchema().getRequired().contains("id"));

        ToolDefinition create = byName(tools, "createOrder");
        Map<String, SchemaProperty> createProps = create.getInputSchema().getProperties();
        assertEquals("BODY", createProps.get("customerName").getLocation());
        assertEquals("string", createProps.get("item").getType());
        assertEquals("number", createProps.get("price").getType());
        assertTrue(create.getInputSchema().getRequired().contains("customerName"));
        assertTrue(create.getInputSchema().getRequired().contains("item"));
    }

    private static ToolDefinition byName(List<ToolDefinition> tools, String name) {
        return tools.stream()
                .filter(t -> name.equals(t.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing tool " + name));
    }
}
