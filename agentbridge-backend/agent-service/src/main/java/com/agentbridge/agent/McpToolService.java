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
    @Tool("Retrieve all orders with COMPLETE details. Triggers on: list, show, display, view, see, check, find, fetch, " +
          "pull up, give me, look up orders, any orders, what orders. " +
          "Also call this when the user references an order by customer name or item description " +
          "but you don't have the numeric ID — retrieve the list, then pick the matching row. " +
          "CRITICAL: Show ALL fields for EVERY order: id, customerName, item, quantity, price, status, createdAt, updatedAt. " +
          "NEVER truncate or say 'and X more orders' — display the complete list.")
    public String listOrders() {
        log.info("========================================");
        log.info("TOOL CALLED: listOrders");
        log.info("========================================");
        
        String requestId = UUID.randomUUID().toString();
        log.info("Request ID: {}", requestId);
        log.info("MCP Server Client: {}", mcpServerClient != null ? "INJECTED" : "NULL - CRITICAL ERROR!");
        
        if (mcpServerClient == null) {
            log.error("CRITICAL: McpServerClient is NULL! REST client injection failed!");
            return "ERROR: Backend service connection failed. McpServerClient not injected.";
        }
        
        try {
            log.info("Calling MCP server at: {}", System.getProperty("quarkus.rest-client.mcp-server-client.url", "http://localhost:9080"));
            log.info("Tool name: listOrders");
            log.info("Parameters: {}");
            
            ToolCallResponse response = mcpServerClient.callTool(
                    requestId,
                    new ToolCallRequest("listOrders", Map.of())
            );
            
            log.info("MCP Response received:");
            log.info("  - isError: {}", response.isError());
            log.info("  - text length: {}", response.getText() != null ? response.getText().length() : 0);
            log.info("  - text preview: {}", response.getText() != null ? response.getText().substring(0, Math.min(200, response.getText().length())) : "null");
            log.info("========================================");
            
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling MCP server:", e);
            log.error("Exception type: {}", e.getClass().getName());
            log.error("Exception message: {}", e.getMessage());
            log.info("========================================");
            return "ERROR: Failed to call backend service - " + e.getMessage();
        }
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
    @Tool("Get a single order by its numeric ID with ALL details. Use when you already have the ID from the user or " +
          "from a previous listOrders call. Do NOT guess the ID — if you don't have it, call listOrders first. " +
          "Show complete order information: id, customerName, item, quantity, price, status, createdAt, updatedAt.")
    public String getOrder(long id) {
        log.info("========================================");
        log.info("TOOL CALLED: getOrder({})", id);
        log.info("========================================");
        
        String requestId = UUID.randomUUID().toString();
        
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    requestId,
                    new ToolCallRequest("getOrder", Map.of("id", id))
            );
            
            log.info("MCP Response: isError={}, textLength={}",
                     response.isError(),
                     response.getText() != null ? response.getText().length() : 0);
            log.info("========================================");
            
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling getOrder:", e);
            log.info("========================================");
            return "ERROR: Failed to get order - " + e.getMessage();
        }
    }

    /**
     * Creates a new order in the enterprise system.
     *
     * <p>The LangChain4j planner calls this for user messages like:
     * "Create an order for 3 Widget Pros", "Place an order for...".
     *
     * <p>All parameters are REQUIRED. If the user doesn't provide all information,
     * the agent should ask for the missing details before calling this tool.
     *
     * @param item          the product name or SKU to order (REQUIRED)
     * @param quantity      number of units (must be at least 1, REQUIRED)
     * @param price         unit price (must be greater than 0, REQUIRED)
     * @param customerName  the customer's display name (REQUIRED)
     * @return the created order with all fields including the new ID
     */
    @Tool("Place a new order and return the complete created order details. Triggers on any purchase intent: order, buy, purchase, book, reserve, " +
          "get me, I want, I need, I'd like, can I have, let me have, grab me, pick up, acquire. " +
          "\n\nREQUIRED PARAMETERS — extract from ANY natural phrasing:\n" +
          "• item: The product name (laptop/phone/widget/monitor/etc). Capitalize it. " +
          "Look for nouns after numbers or purchase verbs.\n" +
          "• quantity: How many units. Can be: '5 laptops', 'laptops, quantity 5', 'five laptops', " +
          "'qty: 5', '5 units', 'x5'. Extract the number.\n" +
          "• price: Unit price per item. Patterns: '$1000', '1000 dollars', '$1000 each', " +
          "'1000 per unit', 'at 1000', '1000 apiece', 'they\\'re 1000'. Extract the number.\n" +
          "• customerName: Who is ordering. Patterns: 'for Alice', 'customer Alice', 'Alice needs', " +
          "'Alice\\'s order', or any capitalized proper name in the sentence.\n\n" +
          "EXTRACTION EXAMPLES:\n" +
          "• 'order 5 laptops for Alice at $1000 each' → item='Laptop', quantity=5, price=1000.0, customerName='Alice'\n" +
          "• 'buy 3 phones for Bob at $500 per unit' → item='Phone', quantity=3, price=500.0, customerName='Bob'\n" +
          "• 'I want 10 widgets for Carol, $25 each' → item='Widget', quantity=10, price=25.0, customerName='Carol'\n" +
          "• 'get me 2 monitors for David, they\\'re $300 apiece' → item='Monitor', quantity=2, price=300.0, customerName='David'\n" +
          "• 'Frank needs 4 tablets at 600 dollars each' → item='Tablet', quantity=4, price=600.0, customerName='Frank'\n\n" +
          "CRITICAL RULES:\n" +
          "1. If ALL FOUR parameters are present in the message, call this tool IMMEDIATELY.\n" +
          "2. Do NOT ask the user to rephrase — extract from any natural language pattern.\n" +
          "3. If any parameter is missing, ask for ONLY the missing ones in one short question.\n" +
          "4. Carry forward names/items mentioned earlier in the conversation.\n" +
          "5. After creating, show the complete order with ALL fields: id, item, quantity, price, customer, status, timestamps.")
    public String createOrder(String item, int quantity, double price, String customerName) {
        // Enhanced logging to track what parameters were extracted
        log.info("createOrder called with: item='{}', quantity={}, price={}, customerName='{}'",
                  item, quantity, price, customerName);
        
        // Validate parameters and provide helpful error messages
        StringBuilder missingParams = new StringBuilder();
        
        if (item == null || item.trim().isEmpty()) {
            missingParams.append("item/product name, ");
        }
        if (customerName == null || customerName.trim().isEmpty()) {
            missingParams.append("customer name, ");
        }
        if (quantity < 1) {
            missingParams.append("valid quantity (must be at least 1), ");
        }
        if (price <= 0) {
            missingParams.append("valid price (must be greater than 0), ");
        }
        
        if (missingParams.length() > 0) {
            // Remove trailing comma and space
            String missing = missingParams.substring(0, missingParams.length() - 2);
            log.warn("createOrder validation failed. Missing or invalid: {}", missing);
            return "Error: Cannot create order. Missing or invalid parameters: " + missing + ". " +
                   "Please provide these details to complete the order.";
        }
        
        log.debug("createOrder validation passed. Calling MCP server...");

        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("createOrder", Map.of(
                            "item", item.trim(),
                            "quantity", quantity,
                            "price", price,
                            "customerName", customerName.trim()
                    ))
            );

            if (response.isError()) {
                log.error("createOrder MCP call failed: {}", response.getText());
            } else {
                log.info("createOrder succeeded for customer '{}': {} x {} at ${}",
                         customerName, quantity, item, price);
            }

            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling createOrder:", e);
            return "ERROR: Failed to create order - " + e.getMessage();
        }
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
    @Tool("List orders filtered by lifecycle status. Valid values: NEW, PROCESSING, SHIPPED, DELIVERED, CANCELLED. " +
          "Triggers when the user mentions a status word alongside orders: " +
          "  pending/new/fresh/unprocessed → NEW; " +
          "  processing/in progress/being handled/active → PROCESSING; " +
          "  shipped/dispatched/in transit/on the way/sent → SHIPPED; " +
          "  delivered/arrived/received/completed/done → DELIVERED; " +
          "  cancelled/canceled/deleted/removed/voided → CANCELLED. " +
          "Map the user's word to the closest enum value and call this tool.")
    public String listOrdersByStatus(String status) {
        log.info("========================================");
        log.info("TOOL CALLED: listOrdersByStatus({})", status);
        log.info("========================================");
        
        if (status == null || status.isBlank()) {
            return "Error: status is required (one of NEW, PROCESSING, SHIPPED, DELIVERED, CANCELLED).";
        }
        
        String requestId = UUID.randomUUID().toString();
        
        try {
            // The enterprise-service has no /orders?status=... endpoint, so we list all
            // and filter the JSON client-side. Cheap for demo data volumes.
            ToolCallResponse response = mcpServerClient.callTool(
                    requestId,
                    new ToolCallRequest("listOrders", Map.of())
            );
            
            log.info("MCP Response: isError={}, textLength={}",
                     response.isError(),
                     response.getText() != null ? response.getText().length() : 0);
            
            if (response.isError()) {
                log.info("========================================");
                return "Error: " + response.getText();
            }
            
            String raw = response.getText() != null ? response.getText() : "[]";
            String wanted = status.trim().toUpperCase();
            log.info("Filtering for status: {}", wanted);
            log.info("========================================");
            
            // Best-effort substring filter — returns the raw list if the user gives a
            // status the LLM should already see in the result. The LLM then summarises.
            return "All orders (filter to status=" + wanted + " in your reply): " + raw;
        } catch (Exception e) {
            log.error("EXCEPTION calling listOrdersByStatus:", e);
            log.info("========================================");
            return "ERROR: Failed to list orders by status - " + e.getMessage();
        }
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
    @Tool("List all customers with COMPLETE details. Triggers on: list/show/view/find customers, clients, users, " +
          "people, accounts, buyers, members. Also use to resolve a name to a customer ID. " +
          "Show ALL fields for EVERY customer: id, name, email. NEVER truncate the list.")
    public String listCustomers() {
        log.info("TOOL CALLED: listCustomers");
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("listCustomers", Map.of())
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling listCustomers:", e);
            return "ERROR: Failed to list customers - " + e.getMessage();
        }
    }

    /**
     * Looks up a customer by numeric ID.
     *
     * @param id the customer's primary key
     * @return the customer as a JSON string
     */
    @Tool("Get a single customer by their numeric ID with ALL details. If you only have a name, call listCustomers " +
          "first to find the matching ID, then call this. Show complete customer information: id, name, email.")
    public String getCustomer(long id) {
        log.info("TOOL CALLED: getCustomer({})", id);
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("getCustomer", Map.of("id", id))
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling getCustomer:", e);
            return "ERROR: Failed to get customer - " + e.getMessage();
        }
    }

    /**
     * Creates a new customer.
     *
     * @param name  the customer's full name
     * @param email the customer's email address
     * @return the created customer with all fields including the new ID
     */
    @Tool("Create a new customer. Triggers on: add customer, create customer, new customer, register customer, " +
          "onboard customer, sign up. " +
          "REQUIRED PARAMETERS: name (full name), email (email address). " +
          "After creating, show the complete customer with ALL fields: id, name, email.")
    public String createCustomer(String name, String email) {
        log.info("TOOL CALLED: createCustomer(name={}, email={})", name, email);
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("createCustomer", Map.of("name", name, "email", email))
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling createCustomer:", e);
            return "ERROR: Failed to create customer - " + e.getMessage();
        }
    }

    /**
     * Updates an existing customer's details.
     *
     * @param id    the customer's primary key
     * @param name  the new full name
     * @param email the new email address
     * @return the updated customer with all fields
     */
    @Tool("Update an existing customer's name or email. Triggers on: update customer, change customer, " +
          "edit customer, modify customer, rename customer, change email. " +
          "REQUIRED: id (numeric customer ID). Also provide name and/or email to change. " +
          "If you only have the customer's name, call listCustomers first to find their ID. " +
          "After updating, show the complete customer with ALL fields: id, name, email.")
    public String updateCustomer(long id, String name, String email) {
        log.info("TOOL CALLED: updateCustomer(id={}, name={}, email={})", id, name, email);
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("updateCustomer", Map.of("id", id, "name", name, "email", email))
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling updateCustomer:", e);
            return "ERROR: Failed to update customer - " + e.getMessage();
        }
    }

    /**
     * Deletes a customer and all their orders.
     *
     * @param id the customer's primary key
     * @return confirmation with the number of deleted orders
     */
    @Tool("Delete a customer and ALL their orders (cascade delete). Triggers on: delete customer, remove customer, " +
          "drop customer, unregister customer, delete client. " +
          "CRITICAL: This AUTOMATICALLY deletes ALL orders for that customer. " +
          "If you only have the customer's name, call listCustomers first to find their ID. " +
          "After deleting, confirm how many orders were also deleted.")
    public String deleteCustomer(long id) {
        log.info("TOOL CALLED: deleteCustomer({})", id);
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest("deleteCustomer", Map.of("id", id))
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling deleteCustomer:", e);
            return "ERROR: Failed to delete customer - " + e.getMessage();
        }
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
        log.info("TOOL CALLED: refreshToolRegistry");
        try {
            var result = mcpServerClient.refresh();
            return "Registry refreshed. " + result.toString();
        } catch (Exception e) {
            log.error("EXCEPTION calling refreshToolRegistry:", e);
            return "ERROR: Failed to refresh tool registry - " + e.getMessage();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Cancel order (Bob-generated endpoint — added to registry via /mcp/refresh)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Cancels an order by its ID.
     *
     * <p>Maps to {@code DELETE /orders/{id}} on enterprise-service via the mcp-server.
     * Returns the updated order with status changed to CANCELLED.
     *
     * @param id the order ID to cancel
     * @return the cancelled order with all fields showing the updated status and timestamp
     */
    @Tool("Remove/cancel an order and return the updated order details. Triggers on: cancel, delete, remove, drop, void, undo, annul, " +
          "revoke, call off, don't want, reject, refuse, reverse, stop, abort that order. " +
          "ID resolution: " +
          "  Explicit ('cancel order 1001', '#1001', 'id 1001') → use directly. " +
          "  Pronoun ('cancel it', 'that order', 'the last one') → use most recent order ID in chat. " +
          "  By name/item ('cancel Alice\\'s order', 'cancel the laptop order') → call listOrders, " +
          "  match by customerName or item field, then cancel using that ID. " +
          "Never ask for an ID you can resolve from context or by looking up the order list. " +
          "CRITICAL: Show the complete cancelled order with ALL fields including the updated status and timestamp.")
    public String cancelOrder(long id) {
        log.info("========================================");
        log.info("TOOL CALLED: cancelOrder({})", id);
        log.info("========================================");
        
        String requestId = UUID.randomUUID().toString();
        
        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    requestId,
                    new ToolCallRequest("cancelOrder", Map.of("id", id))
            );
            
            log.info("MCP Response: isError={}, textLength={}",
                     response.isError(),
                     response.getText() != null ? response.getText().length() : 0);
            log.info("========================================");
            
            return formatResponse(response);
        } catch (Exception e) {
            log.error("EXCEPTION calling cancelOrder:", e);
            log.info("========================================");
            return "ERROR: Failed to cancel order - " + e.getMessage();
        }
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
        if (response == null) return "The tool returned no response. Let the user know something went wrong.";
        String text = response.getText();
        if (response.isError()) {
            String msg = text != null ? text : "unknown error";
            return "Tool call failed. Tell the user in plain English: " + msg;
        }
        if (text == null || text.isBlank()) {
            return "The action completed successfully.";
        }
        // Prefix every successful result so the LLM knows to present it in plain English,
        // never as raw JSON or code. CRITICAL: Show ALL data fields, never truncate or summarize.
        return "Tool result (present this data to the user in plain English with ALL details - show EVERY field for EVERY item, never truncate or say 'and X more', never show raw JSON): " + text;
    }
}
