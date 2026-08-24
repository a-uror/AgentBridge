package com.agentbridge.scanner;

import com.agentbridge.scanner.model.EndpointMapping;
import com.agentbridge.scanner.model.InputSchema;
import com.agentbridge.scanner.model.SchemaProperty;
import com.agentbridge.scanner.model.ToolDefinition;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Walks an OpenAPI document and produces {@link ToolDefinition}s with
 * {@link InputSchema} populated from path/query/header parameters and
 * JSON request bodies.
 */
public class ToolDefinitionGenerator {

    private static final String[] METHODS = {"get", "post", "put", "delete", "patch"};

    public List<ToolDefinition> generateTools(JsonNode openApiRoot, String serviceBaseUrl) {
        List<ToolDefinition> result = new ArrayList<>();

        JsonNode pathsNode = openApiRoot == null ? null : openApiRoot.get("paths");
        if (pathsNode == null) {
            return result;
        }

        Iterator<String> pathNames = pathsNode.fieldNames();
        while (pathNames.hasNext()) {
            String path = pathNames.next();
            if (path.startsWith("/q/")) {
                continue;
            }
            JsonNode pathNode = pathsNode.get(path);

            for (String method : METHODS) {
                JsonNode methodNode = pathNode.get(method);
                if (methodNode == null || methodNode.isNull()) {
                    continue;
                }

                String toolName;
                JsonNode operationIdNode = methodNode.get("operationId");
                if (operationIdNode != null && !operationIdNode.isNull()) {
                    toolName = operationIdNode.asText();
                } else {
                    toolName = method + path.replaceAll("[/{}]", "");
                }

                String description;
                JsonNode summaryNode = methodNode.get("summary");
                if (summaryNode != null && !summaryNode.isNull()) {
                    description = summaryNode.asText();
                } else {
                    JsonNode descNode = methodNode.get("description");
                    description = descNode != null && !descNode.isNull()
                            ? descNode.asText()
                            : "Call " + method.toUpperCase(Locale.ROOT) + " " + path;
                }

                EndpointMapping endpointMapping = new EndpointMapping();
                endpointMapping.setMethod(method.toUpperCase(Locale.ROOT));
                endpointMapping.setPath(path);
                endpointMapping.setServiceUrl(serviceBaseUrl);

                InputSchema inputSchema = buildInputSchema(openApiRoot, pathNode, methodNode);

                ToolDefinition toolDefinition = new ToolDefinition();
                toolDefinition.setName(toolName);
                toolDefinition.setDescription(description);
                toolDefinition.setInputSchema(inputSchema);
                toolDefinition.setEndpointMapping(endpointMapping);

                result.add(toolDefinition);
            }
        }

        return result;
    }

    private InputSchema buildInputSchema(JsonNode openApiRoot, JsonNode pathNode, JsonNode methodNode) {
        Map<String, SchemaProperty> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        addParameters(openApiRoot, pathNode.get("parameters"), properties, required);
        addParameters(openApiRoot, methodNode.get("parameters"), properties, required);
        addRequestBody(openApiRoot, methodNode.get("requestBody"), properties, required);

        InputSchema inputSchema = new InputSchema();
        inputSchema.setType("object");
        inputSchema.setProperties(properties);
        inputSchema.setRequired(required);
        return inputSchema;
    }

    private void addParameters(
            JsonNode openApiRoot,
            JsonNode parameters,
            Map<String, SchemaProperty> properties,
            List<String> required) {
        if (parameters == null || !parameters.isArray()) {
            return;
        }
        for (JsonNode raw : parameters) {
            JsonNode param = resolveRef(openApiRoot, raw);
            if (param == null) {
                continue;
            }
            JsonNode nameNode = param.get("name");
            if (nameNode == null || nameNode.isNull() || nameNode.asText().isBlank()) {
                continue;
            }
            String name = nameNode.asText();
            String in = textOr(param.get("in"), "query");
            String location = mapInToLocation(in);
            boolean isRequired = "path".equalsIgnoreCase(in)
                    || (param.has("required") && param.get("required").asBoolean(false));

            JsonNode schema = resolveRef(openApiRoot, param.get("schema"));
            SchemaProperty property = new SchemaProperty();
            property.setType(schemaType(schema));
            property.setDescription(firstText(param.get("description"), schema != null ? schema.get("description") : null));
            property.setLocation(location);
            property.setExample(firstExample(param, schema));

            properties.put(name, property);
            if (isRequired && !required.contains(name)) {
                required.add(name);
            }
        }
    }

    private void addRequestBody(
            JsonNode openApiRoot,
            JsonNode requestBodyNode,
            Map<String, SchemaProperty> properties,
            List<String> required) {
        if (requestBodyNode == null || requestBodyNode.isNull()) {
            return;
        }
        JsonNode requestBody = resolveRef(openApiRoot, requestBodyNode);
        if (requestBody == null) {
            return;
        }
        JsonNode content = requestBody.get("content");
        if (content == null) {
            return;
        }
        JsonNode jsonMedia = content.get("application/json");
        if (jsonMedia == null) {
            Iterator<String> mediaTypes = content.fieldNames();
            if (mediaTypes.hasNext()) {
                jsonMedia = content.get(mediaTypes.next());
            }
        }
        if (jsonMedia == null) {
            return;
        }
        JsonNode schema = resolveRef(openApiRoot, jsonMedia.get("schema"));
        if (schema == null) {
            return;
        }
        JsonNode propertiesNode = schema.get("properties");
        if (propertiesNode == null || !propertiesNode.isObject()) {
            return;
        }

        JsonNode requiredNode = schema.get("required");
        Iterator<String> names = propertiesNode.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            JsonNode fieldSchema = resolveRef(openApiRoot, propertiesNode.get(name));
            SchemaProperty property = new SchemaProperty();
            property.setType(schemaType(fieldSchema));
            property.setDescription(fieldSchema != null ? textOr(fieldSchema.get("description"), null) : null);
            property.setLocation("BODY");
            property.setExample(fieldSchema != null ? firstExample(null, fieldSchema) : null);
            properties.put(name, property);
        }
        if (requiredNode != null && requiredNode.isArray()) {
            for (JsonNode item : requiredNode) {
                String name = item.asText();
                if (!name.isBlank() && !required.contains(name)) {
                    required.add(name);
                }
            }
        }
    }

    private JsonNode resolveRef(JsonNode openApiRoot, JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        JsonNode ref = node.get("$ref");
        if (ref == null || ref.isNull()) {
            return node;
        }
        String pointer = ref.asText();
        if (!pointer.startsWith("#/")) {
            return node;
        }
        JsonNode current = openApiRoot;
        for (String part : pointer.substring(2).split("/")) {
            if (current == null) {
                return node;
            }
            current = current.get(part.replace("~1", "/").replace("~0", "~"));
        }
        return current != null ? current : node;
    }

    private static String mapInToLocation(String in) {
        if (in == null) {
            return "QUERY";
        }
        return switch (in.toLowerCase(Locale.ROOT)) {
            case "path" -> "PATH";
            case "header" -> "HEADER";
            case "cookie" -> "HEADER";
            default -> "QUERY";
        };
    }

    private static String schemaType(JsonNode schema) {
        if (schema == null) {
            return "string";
        }
        JsonNode type = schema.get("type");
        if (type != null && !type.isNull()) {
            String value = type.asText();
            if ("integer".equals(value) || "number".equals(value)
                    || "boolean".equals(value) || "object".equals(value)
                    || "array".equals(value) || "string".equals(value)) {
                return value;
            }
        }
        if (schema.has("properties")) {
            return "object";
        }
        if (schema.has("items")) {
            return "array";
        }
        return "string";
    }

    private static String firstText(JsonNode a, JsonNode b) {
        if (a != null && !a.isNull() && !a.asText().isBlank()) {
            return a.asText();
        }
        if (b != null && !b.isNull() && !b.asText().isBlank()) {
            return b.asText();
        }
        return null;
    }

    private static String firstExample(JsonNode param, JsonNode schema) {
        if (param != null) {
            JsonNode example = param.get("example");
            if (example != null && !example.isNull()) {
                return example.asText();
            }
        }
        if (schema != null) {
            JsonNode example = schema.get("example");
            if (example != null && !example.isNull()) {
                return example.asText();
            }
        }
        return null;
    }

    private static String textOr(JsonNode node, String fallback) {
        if (node == null || node.isNull() || node.asText().isBlank()) {
            return fallback;
        }
        return node.asText();
    }
}
