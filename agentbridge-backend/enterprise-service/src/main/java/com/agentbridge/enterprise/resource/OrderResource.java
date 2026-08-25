package com.agentbridge.enterprise.resource;

import com.agentbridge.enterprise.dto.CreateOrderRequest;
import com.agentbridge.enterprise.entity.Customer;
import com.agentbridge.enterprise.entity.Order;
import com.agentbridge.enterprise.entity.OrderStatus;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Orders")
@ApplicationScoped
public class OrderResource {

    @GET
    @Operation(operationId = "listOrders", summary = "List all orders", description = "Use this endpoint to retrieve all orders")
    public List<Order> listOrders() {
        return Order.listAll();
    }

    @GET
    @Path("/status/{status}")
    @Operation(
            operationId = "listOrdersByStatus",
            summary = "List orders filtered by lifecycle status",
            description = "Returns orders matching the given status. "
                    + "Canonical values: NEW, PROCESSING, SHIPPED, CANCELLED. "
                    + "Aliases: pending/open → NEW (there is no DELIVERED status)."
    )
    public Response listOrdersByStatus(@PathParam("status") String status) {
        if (status == null || status.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "status is required. Use NEW, PROCESSING, SHIPPED, or CANCELLED."))
                    .build();
        }
        OrderStatus parsed = parseOrderStatus(status);
        if (parsed == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Invalid status '" + status
                            + "'. Use NEW, PROCESSING, SHIPPED, or CANCELLED "
                            + "(pending maps to NEW)."))
                    .build();
        }
        return Response.ok(Order.list("status", parsed)).build();
    }

    /**
     * Maps path/query status text to the enum, including common natural-language aliases.
     */
    static OrderStatus parseOrderStatus(String status) {
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        // Small-model / chat aliases for NEW
        if ("PENDING".equals(normalized) || "OPEN".equals(normalized)) {
            return OrderStatus.NEW;
        }
        try {
            return OrderStatus.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @GET
    @Path("/{id}")
    @Operation(operationId = "getOrder", summary = "Get order by ID")
    public Response getOrder(@PathParam("id") Long id) {
        Order order = Order.findById(id);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(order).build();
    }

    @POST
    @Transactional
    @Operation(operationId = "createOrder", summary = "Create a new order")
    public Response createOrder(@Valid CreateOrderRequest request) {
        // Find customer by name (for backward compatibility) or create if doesn't exist
        Customer customer = Customer.find("name", request.getCustomerName()).firstResult();
        
        if (customer == null) {
            // Auto-create customer with generated email if not exists
            customer = new Customer();
            customer.setName(request.getCustomerName());
            // Generate email from name: "John Doe" -> "john.doe@agentbridge.local"
            String email = request.getCustomerName().toLowerCase()
                .replaceAll("\\s+", ".")
                .replaceAll("[^a-z0-9.]", "") + "@agentbridge.local";
            customer.setEmail(email);
            customer.persist();
        }
        
        Order order = new Order();
        order.setCustomer(customer);  // This also sets customerName
        order.setItem(request.getItem());
        order.setQuantity(request.getQuantity());
        order.setPrice(request.getPrice());
        order.setStatus(OrderStatus.NEW);
        order.persist();
        
        return Response.status(Response.Status.CREATED).entity(order).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(operationId = "cancelOrder", summary = "Cancel an order",
               description = "Cancels an order by setting its status to CANCELLED and returns the updated order with all fields")
    public Response deleteOrder(@PathParam("id") Long id) {
        Order order = Order.findById(id);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        // Set status to CANCELLED instead of deleting
        order.setStatus(OrderStatus.CANCELLED);
        order.persist();
        // Return the updated order with all fields so the agent can show what changed
        return Response.ok(order).build();
    }
}

