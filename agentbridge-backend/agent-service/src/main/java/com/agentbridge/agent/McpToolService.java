package com.agentbridge.agent;

import com.agentbridge.agent.model.ToolCallRequest;
import com.agentbridge.agent.model.ToolCallResponse;
import dev.langchain4j.agent.tool.Tool;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;

/**
 * LangChain4j {@code @Tool} methods that bridge natural language intents to MCP tool calls.
 *
 * <p>Each method in this class is annotated with {@link Tool} so the LangChain4j planner
 * (inside {@link AgentBridgeAssistant}) can decide which one to call based on the user's
 * message. The planner reads the tool descriptions to make its decision.
 *
 * <p>Tool call flow:
 * <pre>
 *   User message → AgentBridgeAssistant → (LangChain4j planner selects @Tool)
 *     → McpToolService.listOrders()
 *       → McpServerClient.callTool("listOrders", {})
 *         → POST /mcp/tools/call (Liberty mcp-server)
 *           → GET /orders (enterprise-service)
 *         ← JSON response
 *       ← raw JSON string
 *     ← formatted string
 *   → AgentBridgeAssistant formats NL response ← user sees result
 * </pre>
 *
 * <p>Each tool method builds a {@link ToolCallRequest}, sends it to the mcp-server
 * via {@link McpServerClient}, and returns the raw JSON result as a String.
 * LangChain4j then formats this into a natural-language reply.
 *
 * <p>IBM Bob will add tool methods to this class (e.g., {@code cancelOrder}) when
 * it generates the new endpoint during the hackathon demo.
 */
@ApplicationScoped
public class McpToolService {

    private static final Logger log = LoggerFactory.getLogger(McpToolService.class);

    @Inject
    @RestClient
    McpServerClient mcpServerClient;

    // ──────────────────────────────────────────────────────────────────────────
    // Order tools
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Lists all orders in the enterprise system.
     *
     * <p>Maps to {@code GET /orders} on enterprise-service via the mcp-server.
     * The LangChain4j planner calls this for user messages like:
     * "List my orders", "Show all orders", "What orders do we have?".
     *
     * @return JSON array of all orders as a string
     */
    @Tool("List all orders in the enterprise system. Use this when the user asks to see, list, or show orders.")
    public String listOrders() {
        log.debug("Tool call: listOrders");
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("listOrders", Map.of())
        );
        return formatResponse(response);
    }

    /**
     * Retrieves a single order by its numeric ID.
     *
     * <p>The LangChain4j planner calls this when the user references a specific
     * order number: "Get order 1001", "Show me order number 1002".
     *
     * @param id the numeric order ID to retrieve
     * @return the order as a JSON string, or an error message
     */
    @Tool("Get a specific order by its numeric ID. Use when the user asks about a specific order number.")
    public String getOrder(long id) {
        log.debug("Tool call: getOrder({})", id);
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("getOrder", Map.of("id", id))
        );
        return formatResponse(response);
    }

    /**
     * Creates a new order in the enterprise system.
     *
     * <p>The LangChain4j planner calls this for user messages like:
     * "Create an order for 3 Widget Pros", "Place an order for...".
     *
     * @param product       the product name or SKU to order
     * @param quantity      number of units (must be at least 1)
     * @param price         unit price
     * @param customerName  the customer's display name
     * @param customerEmail the customer's email address
     * @return the created order as a JSON string
     */
    @Tool("Create a new order. Use when the user asks to place, create, or add a new order. " +
          "Extract: product name, quantity, price, customer name, and customer email from the message.")
    public String createOrder(String product, int quantity, double price,
                              String customerName, String customerEmail) {
        log.debug("Tool call: createOrder({}, qty={}, price={})", product, quantity, price);
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("createOrder", Map.of(
                        "product", product,
                        "quantity", quantity,
                        "price", price,
                        "customerName", customerName != null ? customerName : "",
                        "customerEmail", customerEmail != null ? customerEmail : ""
                ))
        );
        return formatResponse(response);
    }

    /**
     * Lists orders filtered by their lifecycle status.
     *
     * <p>The LangChain4j planner calls this for user messages like:
     * "Show me all pending orders", "Which orders are shipped?".
     *
     * @param status the order status filter: PENDING, CONFIRMED, SHIPPED, DELIVERED, or CANCELLED
     * @return JSON array of matching orders
     */
    @Tool("List orders filtered by status. Valid statuses: PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED. " +
          "Use when the user asks for orders with a specific status.")
    public String listOrdersByStatus(String status) {
        log.debug("Tool call: listOrdersByStatus({})", status);
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("listByStatus", Map.of("status", status.toUpperCase()))
        );
        return formatResponse(response);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Customer tools
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Lists all registered customers.
     *
     * <p>The LangChain4j planner calls this for user messages like:
     * "List all customers", "Show me our customers".
     *
     * @return JSON array of all customers
     */
    @Tool("List all customers registered in the enterprise system.")
    public String listCustomers() {
        log.debug("Tool call: listCustomers");
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("listCustomers", Map.of())
        );
        return formatResponse(response);
    }

    /**
     * Looks up a customer by numeric ID.
     *
     * @param id the customer's primary key
     * @return the customer as a JSON string
     */
    @Tool("Get a specific customer by their numeric ID.")
    public String getCustomer(long id) {
        log.debug("Tool call: getCustomer({})", id);
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("getCustomer", Map.of("id", id))
        );
        return formatResponse(response);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Registry tool
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Triggers a registry refresh and returns the updated tool list.
     *
     * <p>The LangChain4j planner can call this if the user says
     * "Refresh the tools" or "Reload the tool registry".
     *
     * @return refresh statistics as a string
     */
    @Tool("Refresh the MCP tool registry by re-scanning the enterprise service. " +
          "Use when the user asks to refresh tools or after new features are added.")
    public String refreshToolRegistry() {
        log.debug("Tool call: refreshToolRegistry");
        var result = mcpServerClient.refresh();
        return "Registry refreshed. " + result.toString();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Cancel order (Bob-generated endpoint — added to registry via /mcp/refresh)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Cancels an order by its ID.
     *
     * <p>Maps to {@code POST /orders/{id}/cancel} on enterprise-service via the mcp-server.
     * This endpoint is generated by IBM Bob during the live hackathon demo:
     * <ol>
     *   <li>User: "Add order cancellation endpoint"</li>
     *   <li>Agent calls developFeature("create", "Add POST /orders/{id}/cancel...")</li>
     *   <li>Bob generates the endpoint + Quarkus hot-reloads</li>
     *   <li>Agent auto-refreshes the tool registry</li>
     *   <li>User: "Cancel order 1001" → agent calls THIS method</li>
     * </ol>
     *
     * @param id the order ID to cancel
     * @return confirmation or error message
     */
    @Tool("Cancel an order by its numeric ID. Use when the user asks to cancel a specific order. " +
          "Extract the order ID from the message. The order must exist and not already be cancelled.")
    public String cancelOrder(long id) {
        log.debug("Tool call: cancelOrder({})", id);
        ToolCallResponse response = mcpServerClient.callTool(
                UUID.randomUUID().toString(),
                new ToolCallRequest("cancelOrder", Map.of("id", id))
        );
        return formatResponse(response);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Formats a {@link ToolCallResponse} into a string the LangChain4j agent
     * can include in its natural-language reply.
     *
     * @param response the MCP tool call response
     * @return a string representation of the result or the error message
     */
    private String formatResponse(ToolCallResponse response) {
        if (response.isSuccess()) {
            return response.getResult() != null ? response.getResult().toString() : "Success";
        } else {
            return "Error: " + response.getErrorMessage();
        }
    }
}
